package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.time.Duration;
import java.time.Instant;

/**
 * Interface + Polymorphism: each food type caps how long it may stay on sale and how early
 * selling must stop before the printed expiry.
 */
public interface FoodSafetyPolicy {

    FoodType getFoodType();

    /** Longest time an item of this type may be listed, counted from the listing instant. */
    Duration maxListingDuration();

    /** Minimum stop-selling buffer before expiry for this type. */
    Duration minimumBuffer();

    /** Effective buffer = the stricter of the policy minimum and the platform-wide setting. */
    default Duration effectiveBuffer(Duration configuredBuffer) {
        return configuredBuffer.compareTo(minimumBuffer()) > 0 ? configuredBuffer : minimumBuffer();
    }

    /** Last instant the item may be sold: the earlier of (expiry - buffer) and (listedAt + cap). */
    default Instant sellUntil(Instant listedAt, Instant expiryAt, Duration configuredBuffer) {
        Instant byExpiry = expiryAt.minus(effectiveBuffer(configuredBuffer));
        Instant byCap = listedAt.plus(maxListingDuration());
        return byExpiry.isBefore(byCap) ? byExpiry : byCap;
    }

    default boolean isSafeToSell(Instant listedAt, Instant expiryAt, Duration configuredBuffer, Instant now) {
        return !now.isBefore(listedAt) && now.isBefore(sellUntil(listedAt, expiryAt, configuredBuffer));
    }
}
