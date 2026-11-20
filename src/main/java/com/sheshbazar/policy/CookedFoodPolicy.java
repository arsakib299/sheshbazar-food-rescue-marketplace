package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.time.Duration;

/** Polymorphism: cooked meals are listed for at most 12 hours and stop selling 1 hour before expiry. */
public class CookedFoodPolicy implements FoodSafetyPolicy {

    @Override
    public FoodType getFoodType() {
        return FoodType.COOKED;
    }

    @Override
    public Duration maxListingDuration() {
        return Duration.ofHours(12);
    }

    @Override
    public Duration minimumBuffer() {
        return Duration.ofHours(1);
    }
}
