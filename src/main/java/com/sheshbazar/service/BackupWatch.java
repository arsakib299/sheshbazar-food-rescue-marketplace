package com.sheshbazar.service;

import com.sheshbazar.repository.SettingsRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Watches the daily database backup, which runs on the owner's computer (not on this server). After each run the
 * backup script writes to the settings table: {@code backup.last_ok} (ISO instant) on success, or
 * {@code backup.last_fail} ("ISO instant|reason") on failure. This job e-mails the admin when the latest run failed, or
 * when no backup has succeeded for {@link #STALE} (the computer was off, or the script could not reach the database
 * to report). Nothing happens until the script has reported once, so a setup without the script stays quiet.
 * An alert is repeated at most once per {@link #REPEAT} while the problem lasts.
 */
public class BackupWatch {
    static final String LAST_OK = "backup.last_ok";
    static final String LAST_FAIL = "backup.last_fail";
    static final String ALERTED = "backup.alerted_at";
    static final Duration STALE = Duration.ofHours(36);
    static final Duration REPEAT = Duration.ofHours(24);
    static final Duration CHECK_EVERY = Duration.ofMinutes(15);

    /** Sends one alert e-mail to the admin. */
    public interface Alert {
        void send(String title, String details);
    }

    private final SettingsRepository settings;
    private final Alert alert;
    private final Clock clock;
    private volatile Instant nextCheck = Instant.MIN;

    public BackupWatch(SettingsRepository settings, Alert alert, Clock clock) {
        this.settings = settings;
        this.alert = alert;
        this.clock = clock;
    }

    /** Background job; reads the settings at most every 15 minutes. */
    public void runIfDue() {
        Instant now = clock.instant();
        if (now.isBefore(nextCheck)) {
            return;
        }
        nextCheck = now.plus(CHECK_EVERY);
        check(now);
    }

    void check(Instant now) {
        Optional<Instant> lastOk = settings.get(LAST_OK).flatMap(BackupWatch::instant);
        Optional<String> failValue = settings.get(LAST_FAIL);
        Optional<Instant> lastFail = failValue.flatMap(v -> instant(v.split("\\|", 2)[0]));
        if (lastOk.isEmpty() && lastFail.isEmpty()) {
            return; // the backup script has never reported: not set up here
        }
        boolean failedLast = lastFail.isPresent() && (lastOk.isEmpty() || lastFail.get().isAfter(lastOk.get()));
        boolean stale = lastOk.isEmpty() || Duration.between(lastOk.get(), now).compareTo(STALE) > 0;
        if (!failedLast && !stale) {
            return;
        }
        Instant problemSince = failedLast ? lastFail.get() : lastOk.get().plus(STALE);
        Optional<Instant> alerted = settings.get(ALERTED).flatMap(BackupWatch::instant);
        if (alerted.isPresent() && alerted.get().isAfter(problemSince)
                && now.isBefore(alerted.get().plus(REPEAT))) {
            return;
        }
        String okText = lastOk.map(t -> "Last successful backup: " + hoursAgo(t, now) + ".")
                .orElse("No successful backup has been recorded yet.");
        if (failedLast) {
            String reason = failValue.get().contains("|") ? failValue.get().split("\\|", 2)[1].trim() : "";
            alert.send("The daily database backup failed",
                    "The backup on the owner's computer failed " + hoursAgo(lastFail.get(), now) + ".\n"
                            + (reason.isEmpty() ? "" : "Reason: " + reason + "\n") + okText + "\n"
                            + "Older backups are untouched. Details: SheshBazar_Backups\\tidb\\backup.log.");
        } else {
            alert.send("No database backup for " + Duration.between(lastOk.get(), now).toHours() + " hours",
                    okText + "\nThe daily backup should run at 21:00 on the owner's computer. It may have been off,"
                            + " or the backup could not reach the database. Check SheshBazar_Backups\\tidb\\backup.log.");
        }
        settings.put(ALERTED, now.toString());
    }

    private static String hoursAgo(Instant t, Instant now) {
        long h = Math.max(0, Duration.between(t, now).toHours());
        return h == 0 ? "less than an hour ago" : h + " hour(s) ago";
    }

    private static Optional<Instant> instant(String s) {
        try {
            return Optional.of(Instant.parse(s.trim()));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }
}
