package com.sheshbazar.service;

import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;

/**
 * One-time verification code for the account's e-mail address. The code is e-mailed when an e-mail provider is
 * configured; otherwise, or if sending fails, it goes to the in-app notifications so nobody is locked out.
 * In dev mode it is also returned so the page can show it.
 */
public class OtpService {
    static final Duration VALIDITY = Duration.ofMinutes(10); // e-mail can be slow; 5 wrong tries still end a code
    private static final int MAX_ATTEMPTS = 5;

    /** Where a code was delivered. */
    public enum Channel { EMAIL, IN_APP }

    /**
     * Result of asking for a code: the channel, and the code itself only in dev mode. {@code channel} is null when no
     * new code was sent because one was sent less than a minute ago or today's limit is reached.
     */
    public record Issued(Channel channel, String devCode) {
        public boolean isThrottled() {
            return channel == null;
        }

        public Channel getChannel() {
            return channel;
        }

        public String getDevCode() {
            return devCode;
        }
    }

    private final Notifier notifier;
    private final EmailSender email;
    private final Clock clock;
    private final boolean devMode;
    /** Pending codes keyed by user id, with the resend gap and the daily limits. */
    private final OneTimeCodes codes;

    public OtpService(Notifier notifier, EmailSender email, Clock clock, boolean devMode) {
        this.notifier = notifier;
        this.email = email;
        this.clock = clock;
        this.devMode = devMode;
        this.codes = new OneTimeCodes(VALIDITY, MAX_ATTEMPTS, Duration.ofSeconds(60), clock);
    }

    /** Issues a new code (replacing any earlier one) and delivers it to {@code toEmail}, in the reader's language. */
    public Issued issue(long userId, String toEmail, Locale locale) {
        String code = codes.issue(userId);
        if (code == null) {
            return new Issued(null, null);
        }
        boolean mailed = email.isEnabled() && toEmail != null && !toEmail.isBlank() && mail(toEmail, code, locale);
        if (!mailed) {
            notifier.send(userId, "notify.otp", "/verify-email", code);
        }
        return new Issued(mailed ? Channel.EMAIL : Channel.IN_APP, devMode ? code : null);
    }

    /** True while a code sent to this user can still be entered (not expired, attempts left). */
    public boolean hasPending(long userId) {
        return codes.hasPending(userId);
    }

    public boolean verify(long userId, String code) {
        return codes.verify(userId, code);
    }

    private boolean mail(String toEmail, String code, Locale locale) {
        String[] m = CodeEmail.build("mail.otp", code, VALIDITY.toMinutes(), locale);
        return email.send(toEmail, m[0], m[1], m[2]);
    }
}
