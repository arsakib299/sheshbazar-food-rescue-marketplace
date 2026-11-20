package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTest {
    private static final Instant T0 = Instant.parse("2026-07-01T10:00:00Z");

    @Test
    void totalsAndSavingsFollowFrozenItemPrices() {
        Order o = new Order();
        o.addItem(new OrderItem(1, 10L, "Patty", 2, Money.of(42), Money.of(60)));
        o.addItem(new OrderItem(2, null, "Box", 1, Money.of(150), Money.of(400)));
        assertEquals(Money.of(234), o.getTotal());
        assertEquals(Money.of(520), o.getOriginalTotal());
        assertEquals(Money.of(286), o.getSavings());
        assertEquals(3, o.getItemCount());
    }

    @Test
    void itemCannotCostMoreThanItsOriginalPrice() {
        assertThrows(IllegalArgumentException.class, () -> new OrderItem(1, 1L, "x", 1, Money.of(70), Money.of(60)));
        assertThrows(IllegalArgumentException.class, () -> new OrderItem(1, 1L, "x", 0, Money.of(10), Money.of(60)));
    }

    @Test
    void holdExpiry() {
        Order o = new Order();
        o.setHoldExpiresAt(T0.plus(Duration.ofMinutes(15)));
        assertFalse(o.isHoldExpiredAt(T0));
        assertEquals(Duration.ofMinutes(15), o.holdRemainingAt(T0));
        assertTrue(o.isHoldExpiredAt(T0.plus(Duration.ofMinutes(15))));
        o.setStatus(OrderStatus.CONFIRMED);
        assertFalse(o.isHoldExpiredAt(T0.plus(Duration.ofHours(1))), "only HELD orders expire");
    }

    @Test
    void pickupCodeComparison() {
        Order o = new Order();
        o.setPickupCode("482913");
        assertTrue(o.matchesPickupCode(" 482913 "));
        assertFalse(o.matchesPickupCode("482914"));
        assertFalse(o.matchesPickupCode(null));
    }
}
