package com.sheshbazar.model;

import com.sheshbazar.strategy.PercentageDiscount;
import com.sheshbazar.util.DemoClock;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpiryLogicTest {
    private static final Instant T0 = Instant.parse("2026-04-01T06:00:00Z");
    private static final Duration BUFFER = Duration.ofMinutes(30);

    private static Batch batch(Duration expiresIn, int qty) {
        Batch b = new Batch(1, "B-1", qty, T0.plus(expiresIn), T0);
        b.setId(9);
        return b;
    }

    @Test
    void stopSellingBufferAppliesBeforeExpiry() {
        Batch b = batch(Duration.ofHours(2), 5);
        assertTrue(b.isSellableAt(T0, BUFFER));
        assertTrue(b.isSellableAt(T0.plus(Duration.ofMinutes(89)), BUFFER));
        assertFalse(b.isSellableAt(T0.plus(Duration.ofMinutes(90)), BUFFER));
        assertFalse(b.isSellableAt(T0.plus(Duration.ofHours(3)), BUFFER));
    }

    @Test
    void soldOutOrPausedBatchIsNotSellable() {
        Batch empty = batch(Duration.ofHours(5), 1);
        empty.setQuantity(0);
        assertFalse(empty.isSellableAt(T0, BUFFER));
        Batch paused = batch(Duration.ofHours(5), 3);
        paused.changeStatus(BatchStatus.PAUSED);
        assertFalse(paused.isSellableAt(T0, BUFFER));
    }

    @Test
    void expiryStateBuckets() {
        assertEquals(ExpiryState.FRESH, batch(Duration.ofHours(30), 1).expiryStateAt(T0, BUFFER));
        assertEquals(ExpiryState.SOON, batch(Duration.ofHours(20), 1).expiryStateAt(T0, BUFFER));
        assertEquals(ExpiryState.CRITICAL, batch(Duration.ofHours(5), 1).expiryStateAt(T0, BUFFER));
        assertEquals(ExpiryState.STOP_SELLING, batch(Duration.ofMinutes(20), 1).expiryStateAt(T0, BUFFER));
        assertEquals(ExpiryState.EXPIRED, batch(Duration.ofMinutes(-1), 1).expiryStateAt(T0, BUFFER));
        assertEquals(Duration.ZERO, batch(Duration.ofMinutes(-1), 1).remainingAt(T0));
    }

    private static SingleItemListing listing(Batch b, Duration sellFor, Duration pickupFor) {
        Product p = new Product();
        p.setId(1);
        p.setShopId(3);
        p.setName("Patty");
        p.setCategory(ProductCategory.BAKERY);
        p.setFoodType(FoodType.BAKERY);
        p.setPricing(Money.of(60), Money.of(30));
        return ListingFactory.singleItem(p, b, new PickupWindow(T0, T0.plus(pickupFor)),
                new ExpiryWindow(T0, T0.plus(sellFor)), T0);
    }

    @Test
    void listingDisappearsWhenSellingWindowEnds() {
        SingleItemListing l = listing(batch(Duration.ofHours(6), 4), Duration.ofHours(5), Duration.ofHours(6));
        assertTrue(l.isAvailableAt(T0.plus(Duration.ofHours(4))));
        assertFalse(l.isAvailableAt(T0.plus(Duration.ofHours(5))));
        assertEquals(T0.plus(Duration.ofHours(5)), l.getEndsAt());
    }

    @Test
    void listingDisappearsWhenPickupWindowCloses() {
        SingleItemListing l = listing(batch(Duration.ofHours(10), 4), Duration.ofHours(9), Duration.ofHours(3));
        assertTrue(l.isAvailableAt(T0.plus(Duration.ofHours(2))));
        assertFalse(l.isAvailableAt(T0.plus(Duration.ofHours(3))));
        assertEquals(T0.plus(Duration.ofHours(3)), l.getEndsAt());
    }

    @Test
    void expiredOrEmptyBatchIsNeverAvailable() {
        Batch b = batch(Duration.ofHours(3), 2);
        SingleItemListing l = listing(b, Duration.ofHours(5), Duration.ofHours(5));
        assertFalse(l.isAvailableAt(T0.plus(Duration.ofHours(3))), "past printed expiry");
        b.setQuantity(0);
        assertFalse(l.isAvailableAt(T0), "sold out");
    }

    @Test
    void pausedListingIsNotAvailable() {
        SingleItemListing l = listing(batch(Duration.ofHours(6), 4), Duration.ofHours(5), Duration.ofHours(6));
        l.changeStatus(ListingStatus.PAUSED);
        assertFalse(l.isAvailableAt(T0));
    }

    @Test
    void payablePriceRespectsFloor() {
        SingleItemListing l = listing(batch(Duration.ofHours(6), 4), Duration.ofHours(5), Duration.ofHours(6));
        assertEquals(Money.of(60), l.getPayablePrice());
        l.applyDiscount(new PercentageDiscount(30));
        assertEquals(Money.of(42), l.getPayablePrice());
        l.applyDiscount(new PercentageDiscount(80));
        assertEquals(Money.of(30), l.getPayablePrice());
        assertTrue(l.isFloorApplied());
        assertEquals(Money.of(30), l.getSavingsPerUnit());
    }

    @Test
    void demoClockFastForwardsButNeverRewinds() {
        DemoClock clock = new DemoClock(Clock.fixed(T0, ZoneOffset.UTC), Duration.ZERO);
        clock.advance(Duration.ofHours(6));
        assertEquals(T0.plus(Duration.ofHours(6)), clock.instant());
        assertThrows(IllegalArgumentException.class, () -> clock.advance(Duration.ofHours(-1)));
        clock.reset();
        assertEquals(T0, clock.instant());
    }
}
