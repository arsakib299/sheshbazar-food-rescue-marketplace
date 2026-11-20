package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** Immutable value object: the time span during which an order can be collected from the shop. */
public final class PickupWindow {
    private final Instant start;
    private final Instant end;

    public PickupWindow(Instant start, Instant end) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Pickup window must end after it starts");
        }
        this.start = start;
        this.end = end;
    }

    public Instant getStart() {
        return start;
    }

    public Instant getEnd() {
        return end;
    }

    public boolean contains(Instant now) {
        return !now.isBefore(start) && now.isBefore(end);
    }

    public boolean hasEnded(Instant now) {
        return !now.isBefore(end);
    }

    public Duration length() {
        return Duration.between(start, end);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof PickupWindow w && start.equals(w.start) && end.equals(w.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    @Override
    public String toString() {
        return "PickupWindow[" + start + " - " + end + "]";
    }
}
