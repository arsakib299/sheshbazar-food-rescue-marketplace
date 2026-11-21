package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Free-cancellation rule shared by OrderService.cancel and the customer order page. */
class OrderCancellationTest {
    private static final Instant PICKUP_START = Instant.parse("2026-07-01T12:00:00Z");

    private static Order order(OrderStatus status) {
        Order o = new Order();
        o.setStatus(status);
        o.setPickupWindow(new PickupWindow(PICKUP_START, PICKUP_START.plus(Duration.ofHours(3))));
        return o;
    }

    @Test
    void unpaidHoldCanAlwaysBeCancelled() {
        assertTrue(order(OrderStatus.HELD).isCancellableAt(PICKUP_START.minusSeconds(60)));
        assertTrue(order(OrderStatus.HELD).isCancellableAt(PICKUP_START.plusSeconds(60)));
    }

    @Test
    void confirmedOrderOnlyBeforeThePickupWindowStarts() {
        Order o = order(OrderStatus.CONFIRMED);
        assertTrue(o.isCancellableAt(PICKUP_START.minusMillis(1)));
        assertFalse(o.isCancellableAt(PICKUP_START), "the window has started");
        assertFalse(o.isCancellableAt(PICKUP_START.plus(Duration.ofHours(1))));
    }

    @Test
    void closedOrdersCanNeverBeCancelledAgain() {
        Instant early = PICKUP_START.minus(Duration.ofHours(2));
        for (OrderStatus s : new OrderStatus[] {OrderStatus.CANCELLED, OrderStatus.COMPLETED, OrderStatus.EXPIRED, OrderStatus.NO_SHOW}) {
            assertFalse(order(s).isCancellableAt(early), s.name());
        }
    }

    @Test
    void itemDiscountUsesTheSameRoundingAsListings() {
        OrderItem discounted = new OrderItem(24, 25L, "Kalojam 1 kg", 1, Money.of(350), Money.of(500));
        OrderItem plain = new OrderItem(43, 48L, "Kalojam (500 g)", 2, Money.of(240), Money.of(240));
        assertEquals(30, discounted.getDiscountPercent());
        assertEquals(0, plain.getDiscountPercent());
        assertEquals(Money.of(480), plain.getLineTotal());
        // 60 -> 41: 31.67 % below, rounded down like the deal-card badge.
        assertEquals(31, new OrderItem(1, 1L, "x", 1, Money.of(41), Money.of(60)).getDiscountPercent());
        assertEquals(Money.of(41).percentBelow(Money.of(60)), new OrderItem(1, 1L, "x", 1, Money.of(41), Money.of(60)).getDiscountPercent());
    }
}
