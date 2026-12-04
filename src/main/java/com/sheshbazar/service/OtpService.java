package com.sheshbazar.service;

import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.SecureCodes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One-time verification code for the account's e-mail address. The code is e-mailed when an e-mail provider is
 * configured; otherwise, or if sending fails, it goes to the in-app notifications so nobody is locked out.
 * In dev mode it is also returned so the page can show it.
 */
public class OtpService {
    static final Duration VALIDITY = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;

    /** Where a code was delivered. */
    public enum Channel { EMAIL, IN_APP }

    /** Result of sending a code: the channel, and the code itself only in dev mode. */
    public record Issued(Channel channel, String devCode) {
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
    /** Collections + thread safety: pending codes keyed by user id. */
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();

    public OtpService(Notifier notifier, EmailSender email, Clock clock, boolean devMode) {
        this.notifier = notifier;
        this.email = email;
        this.clock = clock;
        this.devMode = devMode;
    }

    /** Issues a new code (replacing any earlier one) and delivers it to {@code toEmail}, in the reader's language. */
    public Issued issue(long userId, String toEmail, Locale locale) {
        String code = SecureCodes.digits(6);
        pending.put(userId, new Pending(code, clock.instant().plus(VALIDITY), 0));
        boolean mailed = email.isEnabled() && toEmail != null && !toEmail.isBlank() && mail(toEmail, code, locale);
        if (!mailed) {
            notifier.send(userId, "notify.otp", "/verify-email", code);
        }
        return new Issued(mailed ? Channel.EMAIL : Channel.IN_APP, devMode ? code : null);
    }

    /** True while a code sent to this user can still be entered (not expired, attempts left). */
    public boolean hasPending(long userId) {
        Pending p = pending.get(userId);
        return p != null && !clock.instant().isAfter(p.expiresAt()) && p.attempts() < MAX_ATTEMPTS;
    }

    public boolean verify(long userId, String code) {
        Instant now = clock.instant();
        Pending p = pending.get(userId);
        if (p == null || now.isAfter(p.expiresAt()) || p.attempts() >= MAX_ATTEMPTS) {
            pending.remove(userId);
            return false;
        }
        if (p.code().equals(code == null ? "" : code.trim())) {
            pending.remove(userId);
            return true;
        }
        pending.put(userId, new Pending(p.code(), p.expiresAt(), p.attempts() + 1));
        return false;
    }

    private boolean mail(String toEmail, String code, Locale locale) {
        String[] m = CodeEmail.build("mail.otp", code, VALIDITY.toMinutes(), locale);
        return email.send(toEmail, m[0], m[1], m[2]);
    }

    private record Pending(String code, Instant expiresAt, int attempts) {
    }
}
