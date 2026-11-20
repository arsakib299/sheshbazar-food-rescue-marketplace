package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.time.Duration;

/** Polymorphism: bakery items are listed for at most 48 hours and stop selling 30 minutes before expiry. */
public class BakeryPolicy implements FoodSafetyPolicy {

    @Override
    public FoodType getFoodType() {
        return FoodType.BAKERY;
    }

    @Override
    public Duration maxListingDuration() {
        return Duration.ofHours(48);
    }

    @Override
    public Duration minimumBuffer() {
        return Duration.ofMinutes(30);
    }
}
