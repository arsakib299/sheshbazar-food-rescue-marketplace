package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.util.DemoClock;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * Admin-only demo clock: fast-forwards application time so expiry, alerts and hold release can be shown
 * live. After every jump the background jobs run immediately on the scheduler thread.
 */
public class DemoClockService {
    public static final Set<Integer> ALLOWED_HOURS = Set.of(1, 6, 24);

    private final DemoClock clock;
    private final SettingsService settings;
    private final ListingService listingService;
    private final AuditLogRepository audit;
    private final Runnable runJobsNow;

    public DemoClockService(DemoClock clock, SettingsService settings, ListingService listingService,
                            AuditLogRepository audit, Runnable runJobsNow) {
        this.clock = clock;
        this.settings = settings;
        this.listingService = listingService;
        this.audit = audit;
        this.runJobsNow = runJobsNow;
    }

    public State state() {
        return new State(clock.instant(), clock.getOffset(), settings.stopSellingBuffer());
    }

    public void advance(long adminId, int hours) {
        if (!ALLOWED_HOURS.contains(hours)) {
            throw ValidationException.of("hours", "validation.choice");
        }
        Duration offset = clock.advance(Duration.ofHours(hours));
        settings.saveClockOffset(offset);
        audit.insert(adminId, "CLOCK_ADVANCE", "CLOCK", 0, "+" + hours + "h (offset " + offset.toHours() + "h)",
                clock.instant());
        runJobsNow.run();
    }

    public void reset(long adminId) {
        clock.reset();
        settings.saveClockOffset(Duration.ZERO);
        audit.insert(adminId, "CLOCK_RESET", "CLOCK", 0, null, clock.instant());
        runJobsNow.run();
    }

    /** Changes the platform stop-selling buffer and recomputes sell-until for open listings. */
    public int changeBuffer(long adminId, String minutesValue) {
        int minutes;
        try {
            minutes = Integer.parseInt(minutesValue == null ? "" : minutesValue.trim());
        } catch (NumberFormatException e) {
            throw ValidationException.of("buffer", "validation.number");
        }
        if (minutes < 0 || minutes > 360) {
            throw ValidationException.of("buffer", "validation.range");
        }
        settings.saveStopSellingBuffer(minutes);
        int changed = listingService.recomputeSellUntil();
        audit.insert(adminId, "SETTINGS_BUFFER", "SETTINGS", 0, minutes + " min", clock.instant());
        runJobsNow.run();
        return changed;
    }

    /** What the clock page shows. */
    public record State(Instant appNow, Duration offset, Duration buffer) {
        public Instant getAppNow() {
            return appNow;
        }

        public long getOffsetHours() {
            return offset.toHours();
        }

        public long getOffsetMinutes() {
            return offset.toMinutesPart();
        }

        public long getBufferMinutes() {
            return buffer.toMinutes();
        }

        public boolean isShifted() {
            return !offset.isZero();
        }
    }
}
