package com.sheshbazar.service;

import com.sheshbazar.util.SecureCodes;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived 6-digit codes keyed by user id: each code expires, allows a few wrong tries, works once, and a new
 * code cannot be requested again within {@code resendGap} (so nobody can flood an inbox). On top of that each user
 * gets at most {@link #MAX_ISSUES_PER_DAY} codes and {@link #MAX_FAILURES_PER_DAY} wrong tries per 24 hours: without
 * this limit, asking for a new code every minute would allow thousands of guesses a day and, over weeks, a real
 * chance of guessing a reset code. Kept in memory: a restart only means requesting a new code.
 */
public class OneTimeCodes {
    private final Duration validity;
    private final int maxAttempts;
    private final Duration resendGap;
    private final Clock clock;
    static final int MAX_ISSUES_PER_DAY = 10;
    static final int MAX_FAILURES_PER_DAY = 20;
    private static final Duration DAY = Duration.ofHours(24);

    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();
    /** Codes issued and wrong tries per user in the current 24-hour window. */
    private final Map<Long, Budget> budgets = new ConcurrentHashMap<>();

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
        Budget b = budget(userId, now);
        if (b.issues() >= MAX_ISSUES_PER_DAY || b.failures() >= MAX_FAILURES_PER_DAY) {
            return null;
        }
        budgets.put(userId, new Budget(b.start(), b.issues() + 1, b.failures()));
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
        Budget b = budget(userId, now);
        if (b.failures() >= MAX_FAILURES_PER_DAY) {
            return false;
        }
        if (p.code().equals(code == null ? "" : code.trim())) {
            pending.remove(userId);
            budgets.remove(userId);
            return true;
        }
        pending.put(userId, new Pending(p.code(), p.issuedAt(), p.expiresAt(), p.attempts() + 1));
        budgets.put(userId, new Budget(b.start(), b.issues(), b.failures() + 1));
        return false;
    }

    /** True while a code for this user can still be entered (not expired, tries left today). */
    public boolean hasPending(long userId) {
        Instant now = clock.instant();
        Pending p = pending.get(userId);
        return p != null && !now.isAfter(p.expiresAt()) && p.attempts() < maxAttempts
                && budget(userId, now).failures() < MAX_FAILURES_PER_DAY;
    }

    private Budget budget(long userId, Instant now) {
        Budget b = budgets.get(userId);
        return b == null || !now.isBefore(b.start().plus(DAY)) ? new Budget(now, 0, 0) : b;
    }

    private record Budget(Instant start, int issues, int failures) {
    }

    private record Pending(String code, Instant issuedAt, Instant expiresAt, int attempts) {
    }
}
