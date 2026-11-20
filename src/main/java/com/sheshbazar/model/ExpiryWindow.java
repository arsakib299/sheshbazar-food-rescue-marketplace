package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable value object: when a listing went on sale and the last instant it may be sold
 * (already including the food-safety cap and the stop-selling buffer).
 */
public final class ExpiryWindow {
    private final Instant listedAt;
    private final Instant sellUntil;

    public ExpiryWindow(Instant listedAt, Instant sellUntil) {
        Objects.requireNonNull(listedAt, "listedAt");
        Objects.requireNonNull(sellUntil, "sellUntil");
        if (!sellUntil.isAfter(listedAt)) {
            throw new IllegalArgumentException("Sell-until must be after the listing time");
        }
        this.listedAt = listedAt;
        this.sellUntil = sellUntil;
    }

    public Instant getListedAt() {
        return listedAt;
    }

    public Instant getSellUntil() {
        return sellUntil;
    }

    public boolean isOpenAt(Instant now) {
        return !now.isBefore(listedAt) && now.isBefore(sellUntil);
    }

    /** Remaining selling time; never negative. */
    public Duration remaining(Instant now) {
        Duration d = Duration.between(now, sellUntil);
        return d.isNegative() ? Duration.ZERO : d;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ExpiryWindow w && listedAt.equals(w.listedAt) && sellUntil.equals(w.sellUntil);
    }

    @Override
    public int hashCode() {
        return Objects.hash(listedAt, sellUntil);
    }

    @Override
    public String toString() {
        return "ExpiryWindow[" + listedAt + " - " + sellUntil + "]";
    }
}
