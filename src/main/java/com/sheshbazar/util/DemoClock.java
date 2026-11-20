package com.sheshbazar.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Injectable Clock (Inheritance from java.time.Clock): real time plus an admin-controlled offset,
 * so expiry, alerts and hold release can be demonstrated without waiting.
 * All time-sensitive code receives a {@link Clock}; nothing calls Instant.now() directly.
 */
public final class DemoClock extends Clock {
    private final Clock base;
    private final AtomicReference<Duration> offset;

    public DemoClock(Clock base, Duration initialOffset) {
        this.base = base;
        this.offset = new AtomicReference<>(initialOffset);
    }

    public Duration advance(Duration by) {
        if (by.isNegative()) {
            throw new IllegalArgumentException("The demo clock only moves forward");
        }
        return offset.updateAndGet(current -> current.plus(by));
    }

    public void reset() {
        offset.set(Duration.ZERO);
    }

    public Duration getOffset() {
        return offset.get();
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.offset(base.withZone(zone), offset.get());
    }

    @Override
    public Instant instant() {
        return base.instant().plus(offset.get());
    }
}
