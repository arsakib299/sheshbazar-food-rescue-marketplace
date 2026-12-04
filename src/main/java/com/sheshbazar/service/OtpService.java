package com.sheshbazar.service;

import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.SecureCodes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mobile OTP. Development fallback only: the code is delivered through the {@link Notifier} interface
 * and, in dev mode, also returned so the page can show it. A real SMS notifier can replace it later.
 */
public class OtpService {
    private static final Duration VALIDITY = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;

    private final Notifier notifier;
    private final Clock clock;
    private final boolean devMode;
    /** Collections + thread safety: pending codes keyed by user id. */
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();

    public OtpService(Notifier notifier, Clock clock, boolean devMode) {
        this.notifier = notifier;
        this.clock = clock;
        this.devMode = devMode;
    }

    /** Issues a new code; returns it only in dev mode (null otherwise). */
    public String issue(long userId) {
        String code = SecureCodes.digits(6);
        pending.put(userId, new Pending(code, clock.instant().plus(VALIDITY), 0));
        notifier.send(userId, "notify.otp", "/verify-mobile", code);
        return devMode ? code : null;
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

    private record Pending(String code, Instant expiresAt, int attempts) {
    }
}
