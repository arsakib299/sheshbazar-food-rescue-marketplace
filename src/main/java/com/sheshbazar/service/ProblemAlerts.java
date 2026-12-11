package com.sheshbazar.service;

import com.sheshbazar.repository.SettingsRepository;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.util.TimeUtil;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * E-mails the admin when the site has a problem: a page that crashed (HTTP 500), a background job that failed, or a
 * restart after the server stopped unexpectedly (crash, out of memory, health-check restart). Throttled: the same
 * problem is mailed at most once per 30 minutes (later ones are counted into the next mail) and at most 12 mails a
 * day, so a broken page can never flood the inbox. Mails contain the page path (never the query string, which can
 * hold tokens), the error type and where in our code it happened; no passwords, sessions or customer data.
 */
public class ProblemAlerts {
    private static final Logger LOG = Logger.getLogger(ProblemAlerts.class.getName());
    static final Duration SAME_PROBLEM_GAP = Duration.ofMinutes(30);
    static final int DAILY_LIMIT = 12;
    /** Settings key: "1" while the app runs, "0" after a clean shutdown (deploys stop the app cleanly). */
    static final String RUNNING_KEY = "app.running";
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss");

    private final EmailSender email;
    private final String adminEmail;
    private final String siteName;
    private final Clock clock;
    private final Map<String, Instant> lastSent = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> suppressed = new ConcurrentHashMap<>();
    private volatile String day = "";
    private final AtomicInteger sentToday = new AtomicInteger();
    private final ExecutorService background = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-problem-mail");
        t.setDaemon(true);
        return t;
    });

    public ProblemAlerts(EmailSender email, String adminEmail, String siteName, Clock clock) {
        this.email = email;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim();
        this.siteName = siteName == null || siteName.isBlank() ? "SheshBazar" : siteName;
        this.clock = clock;
    }

    public boolean isEnabled() {
        return email.isEnabled() && !adminEmail.isEmpty();
    }

    /** A page request failed with an exception (path without the query string). */
    public void pageFailed(String method, String path, Throwable error) {
        report("page:" + path + ":" + rootType(error), "A page crashed (error 500)",
                "Page: " + method + " " + path, error);
    }

    public void jobFailed(String jobName, Throwable error) {
        report("job:" + jobName + ":" + rootType(error), "A background job failed", "Job: " + jobName, error);
    }

    /** The daily database backup (run on the owner's computer) failed or has not run; see {@link BackupWatch}. */
    public void backupProblem(String title, String details) {
        report("backup", title, details, null);
    }

    /** On startup: mails when the previous run did not shut down cleanly; then marks this run as running. */
    public void started(SettingsRepository settings) {
        try {
            boolean unclean = settings.get(RUNNING_KEY).map("1"::equals).orElse(false);
            settings.put(RUNNING_KEY, "1");
            if (unclean) {
                report("restart", "The site restarted after an unexpected stop",
                        "The server stopped without a normal shutdown (crash, out of memory, or the host restarted it"
                                + " because it stopped answering) and has now started again. It is running.", null);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not check the previous shutdown", e);
        }
    }

    /** On a normal shutdown (deploys, restarts from the dashboard). */
    public void stopped(SettingsRepository settings) {
        try {
            settings.put(RUNNING_KEY, "0");
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Could not record the shutdown", e);
        }
    }

    void report(String key, String title, String where, Throwable error) {
        if (!isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        if (!allowed(key, now)) {
            return;
        }
        int alsoHappened = suppressed.computeIfAbsent(key, k -> new AtomicInteger()).getAndSet(0);
        String[] mail = mail(title, where, error, now, alsoHappened);
        background.execute(() -> {
            if (!email.send(adminEmail, mail[0], mail[1], mail[2])) {
                LOG.warning("Problem alert e-mail was not sent: " + title);
            }
        });
    }

    /** Throttle: once per key per 30 minutes, at most 12 a day (Bangladesh day). */
    synchronized boolean allowed(String key, Instant now) {
        String today = now.atZone(TimeUtil.DHAKA).toLocalDate().toString();
        if (!today.equals(day)) {
            day = today;
            sentToday.set(0);
        }
        Instant last = lastSent.get(key);
        if ((last != null && now.isBefore(last.plus(SAME_PROBLEM_GAP))) || sentToday.get() >= DAILY_LIMIT) {
            suppressed.computeIfAbsent(key, k -> new AtomicInteger()).incrementAndGet();
            return false;
        }
        lastSent.put(key, now);
        sentToday.incrementAndGet();
        return true;
    }

    String[] mail(String title, String where, Throwable error, Instant now, int alsoHappened) {
        StringBuilder text = new StringBuilder();
        text.append(title).append(" on ").append(siteName).append(".\n\n");
        text.append("When: ").append(WHEN.format(now.atZone(TimeUtil.DHAKA))).append(" (Bangladesh time)\n");
        text.append(where).append('\n');
        if (alsoHappened > 0) {
            text.append("It also happened ").append(alsoHappened).append(" more time(s) since the last e-mail.\n");
        }
        if (error != null) {
            Throwable root = root(error);
            text.append("\nError: ").append(root.getClass().getName());
            String msg = root.getMessage();
            if (msg != null && !msg.isBlank()) {
                text.append(": ").append(msg.length() > 300 ? msg.substring(0, 300) + "..." : msg);
            }
            text.append("\nWhere in the code:\n");
            int shown = 0;
            for (StackTraceElement e : root.getStackTrace()) {
                if (e.getClassName().startsWith("com.sheshbazar") || shown == 0) {
                    text.append("  at ").append(e).append('\n');
                    if (++shown == 8) {
                        break;
                    }
                }
            }
        }
        if (!title.contains("backup")) { // backups run on the owner's computer; their mail says where the log is
            text.append("\nThe Render logs have the full details (dashboard > sheshbazar > Logs, around the time above).\n");
        }
        String subject = "[" + siteName + "] " + title;
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:640px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#b42318;margin:0 0 12px\">" + escape(title) + "</h2>"
                + "<pre style=\"white-space:pre-wrap;font-size:13px;background:#f6f6f4;padding:12px;border-radius:8px\">"
                + escape(text.toString()) + "</pre></div>";
        return new String[] {subject, text.toString(), html};
    }

    static Throwable root(Throwable t) {
        Throwable r = t;
        int depth = 0;
        while (r.getCause() != null && r.getCause() != r && depth++ < 10) {
            r = r.getCause();
        }
        return r;
    }

    private static String rootType(Throwable t) {
        return t == null ? "" : root(t).getClass().getSimpleName();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public void close() {
        background.shutdown();
    }
}
