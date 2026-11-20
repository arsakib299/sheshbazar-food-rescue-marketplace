package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValueObjectTest {
    private static final Instant T0 = Instant.parse("2026-03-01T06:00:00Z");

    @Test
    void moneyOverloadsAgreeAndCompareByValue() {
        assertEquals(Money.of(120), Money.of("120.00"));
        assertEquals(Money.of(120).hashCode(), Money.of("120").hashCode());
        assertNotEquals(Money.of(120), Money.of(121));
        assertEquals("৳120", Money.of(120).toString());
        assertEquals("৳12.50", Money.of("12.5").toString());
    }

    @Test
    void moneyRejectsNegativeAndClampsSubtraction() {
        assertThrows(IllegalArgumentException.class, () -> Money.of(-1));
        assertThrows(IllegalArgumentException.class, () -> Money.of(""));
        assertEquals(Money.ZERO, Money.of(10).minusOrZero(Money.of(25)));
    }

    @Test
    void percentDiscountRoundsToWholeTaka() {
        assertEquals(Money.of(42), Money.of(60).discountedByPercent(30));
        assertEquals(Money.of(53), Money.of(75).discountedByPercent(30)); // 52.5 rounds half-up
        assertEquals(30, Money.of(42).percentBelow(Money.of(60)));
    }

    @Test
    void pickupWindowValidatesOrderAndContainment() {
        assertThrows(IllegalArgumentException.class, () -> new PickupWindow(T0, T0));
        PickupWindow w = new PickupWindow(T0, T0.plus(Duration.ofHours(2)));
        assertTrue(w.contains(T0.plusSeconds(60)));
        assertFalse(w.contains(T0.plus(Duration.ofHours(2))));
        assertTrue(w.hasEnded(T0.plus(Duration.ofHours(3))));
        assertEquals(w, new PickupWindow(T0, T0.plus(Duration.ofHours(2))));
    }

    @Test
    void expiryWindowNeverReportsNegativeTime() {
        ExpiryWindow w = new ExpiryWindow(T0, T0.plus(Duration.ofHours(1)));
        assertEquals(Duration.ofMinutes(30), w.remaining(T0.plus(Duration.ofMinutes(30))));
        assertEquals(Duration.ZERO, w.remaining(T0.plus(Duration.ofHours(5))));
        assertThrows(IllegalArgumentException.class, () -> new ExpiryWindow(T0, T0.minusSeconds(1)));
    }

    @Test
    void geoPointValidatesRange() {
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(91, 0));
        assertThrows(IllegalArgumentException.class, () -> new GeoPoint(0, 181));
        assertEquals(new GeoPoint(23.7, 90.4), new GeoPoint(23.7, 90.4));
    }

    @Test
    void cartMergesQuantitiesAndCapsPerItem() {
        Cart cart = new Cart();
        cart.add(5, 3);
        cart.add(5, 9);
        assertEquals(Cart.MAX_PER_ITEM, cart.getItems().get(5L));
        cart.update(5, 0);
        assertTrue(cart.isEmpty());
    }
}
