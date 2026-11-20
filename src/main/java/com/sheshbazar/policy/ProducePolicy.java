package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.time.Duration;

/** Polymorphism: fresh fruit and vegetables are listed for at most 5 days, 30-minute buffer. */
public class ProducePolicy implements FoodSafetyPolicy {

    @Override
    public FoodType getFoodType() {
        return FoodType.PRODUCE;
    }

    @Override
    public Duration maxListingDuration() {
        return Duration.ofDays(5);
    }

    @Override
    public Duration minimumBuffer() {
        return Duration.ofMinutes(30);
    }
}
