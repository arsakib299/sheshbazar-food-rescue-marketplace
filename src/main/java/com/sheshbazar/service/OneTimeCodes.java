package com.sheshbazar.service;

import com.sheshbazar.util.SecureCodes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived 6-digit codes keyed by user id: each code expires, allows a few wrong tries, works once, and a new
 * code cannot be requested again within {@code resendGap} (so nobody can flood an inbox). Kept in memory: a
 * restart only means requesting a new code.
 */
public class OneTimeCodes {
    private final Duration validity;
    private final int maxAttempts;
    private final Duration resendGap;
    private final Clock clock;
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();

    public OneTimeCodes(Duration validity, int maxAttempts, Duration resendGap, Clock clock) {
        this.validity = validity;
        this.maxAttempts = maxAttempts;
        this.resendGap = resendGap;
        this.clock = clock;
    }

    public Duration validity() {
        return validity;
    }

    /** A new code replacing any earlier one, or null when the last one was issued less than the resend gap ago. */
    public String issue(long userId) {
        Instant now = clock.instant();
        Pending p = pending.get(userId);
        if (p != null && now.isBefore(p.issuedAt().plus(resendGap))) {
            return null;
        }
        String code = SecureCodes.digits(6);
        pending.put(userId, new Pending(code, now, now.plus(validity), 0));
        return code;
    }

    /** True once for the right code within its validity; wrong tries count towards the limit. */
    public boolean verify(long userId, String code) {
        Instant now = clock.instant();
        Pending p = pending.get(userId);
        if (p == null || now.isAfter(p.expiresAt()) || p.attempts() >= maxAttempts) {
            return false;
        }
        if (p.code().equals(code == null ? "" : code.trim())) {
            pending.remove(userId);
            return true;
        }
        pending.put(userId, new Pending(p.code(), p.issuedAt(), p.expiresAt(), p.attempts() + 1));
        return false;
    }

    private record Pending(String code, Instant issuedAt, Instant expiresAt, int attempts) {
    }
}
