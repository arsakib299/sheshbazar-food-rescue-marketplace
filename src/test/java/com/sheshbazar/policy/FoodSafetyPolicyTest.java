package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoodSafetyPolicyTest {
    private static final Instant LISTED = Instant.parse("2026-02-01T03:00:00Z");
    private static final Duration PLATFORM_BUFFER = Duration.ofMinutes(30);

    @Test
    void factoryReturnsMatchingPolicy() {
        assertInstanceOf(CookedFoodPolicy.class, FoodSafetyPolicyFactory.forType(FoodType.COOKED));
        assertInstanceOf(BakeryPolicy.class, FoodSafetyPolicyFactory.forType(FoodType.BAKERY));
        assertInstanceOf(PackagedPolicy.class, FoodSafetyPolicyFactory.forType(FoodType.PACKAGED));
        assertInstanceOf(ProducePolicy.class, FoodSafetyPolicyFactory.forType(FoodType.PRODUCE));
        for (FoodType t : FoodType.values()) {
            assertEquals(t, FoodSafetyPolicyFactory.forType(t).getFoodType());
        }
    }

    @Test
    void cookedFoodIsCappedAtTwelveHoursEvenIfLabelSaysLater() {
        FoodSafetyPolicy cooked = new CookedFoodPolicy();
        Instant expiry = LISTED.plus(Duration.ofDays(2));
        assertEquals(LISTED.plus(Duration.ofHours(12)), cooked.sellUntil(LISTED, expiry, PLATFORM_BUFFER));
    }

    @Test
    void cookedFoodStopsSellingOneHourBeforeExpiry() {
        FoodSafetyPolicy cooked = new CookedFoodPolicy();
        Instant expiry = LISTED.plus(Duration.ofHours(4));
        Instant until = cooked.sellUntil(LISTED, expiry, PLATFORM_BUFFER);
        assertEquals(expiry.minus(Duration.ofHours(1)), until);
        assertTrue(cooked.isSafeToSell(LISTED, expiry, PLATFORM_BUFFER, until.minusSeconds(1)));
        assertFalse(cooked.isSafeToSell(LISTED, expiry, PLATFORM_BUFFER, until));
    }

    @Test
    void bakeryIsCappedAtFortyEightHours() {
        FoodSafetyPolicy bakery = new BakeryPolicy();
        Instant expiry = LISTED.plus(Duration.ofDays(5));
        assertEquals(LISTED.plus(Duration.ofHours(48)), bakery.sellUntil(LISTED, expiry, PLATFORM_BUFFER));
    }

    @Test
    void packagedUsesPlatformBufferBecauseItsOwnMinimumIsZero() {
        FoodSafetyPolicy packaged = new PackagedPolicy();
        Instant expiry = LISTED.plus(Duration.ofDays(3));
        assertEquals(expiry.minus(PLATFORM_BUFFER), packaged.sellUntil(LISTED, expiry, PLATFORM_BUFFER));
        assertEquals(Duration.ofHours(2), packaged.effectiveBuffer(Duration.ofHours(2)));
    }

    @Test
    void stricterOfPolicyAndPlatformBufferWins() {
        FoodSafetyPolicy cooked = new CookedFoodPolicy();
        assertEquals(Duration.ofHours(1), cooked.effectiveBuffer(Duration.ofMinutes(10)));
        assertEquals(Duration.ofHours(3), cooked.effectiveBuffer(Duration.ofHours(3)));
    }

    @Test
    void produceCappedAtFiveDays() {
        FoodSafetyPolicy produce = new ProducePolicy();
        Instant expiry = LISTED.plus(Duration.ofDays(9));
        assertEquals(LISTED.plus(Duration.ofDays(5)), produce.sellUntil(LISTED, expiry, PLATFORM_BUFFER));
    }

    @Test
    void expiredItemIsNeverSafe() {
        for (FoodType t : FoodType.values()) {
            FoodSafetyPolicy p = FoodSafetyPolicyFactory.forType(t);
            Instant expiry = LISTED.plus(Duration.ofHours(2));
            assertFalse(p.isSafeToSell(LISTED, expiry, PLATFORM_BUFFER, expiry), t.name());
            assertFalse(p.isSafeToSell(LISTED, expiry, PLATFORM_BUFFER, expiry.plusSeconds(1)), t.name());
        }
    }
}
