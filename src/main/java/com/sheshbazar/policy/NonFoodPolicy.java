package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.time.Duration;

/** Polymorphism: soap, shampoo and cleaning products may be listed up to 30 days; only the platform buffer applies. */
public class NonFoodPolicy implements FoodSafetyPolicy {

    @Override
    public FoodType getFoodType() {
        return FoodType.NON_FOOD;
    }

    @Override
    public Duration maxListingDuration() {
        return Duration.ofDays(30);
    }

    @Override
    public Duration minimumBuffer() {
        return Duration.ZERO;
    }
}
