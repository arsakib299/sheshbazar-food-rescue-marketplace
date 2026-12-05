package com.sheshbazar.service;

import com.sheshbazar.model.Order;
import com.sheshbazar.model.PickupWindow;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** "Your pickup ends soon": only orders confirmed before the last half hour of the window are reminded. */
class PickupReminderTest {
    private static final Instant END = Instant.parse("2026-12-05T14:00:00Z");

    private static Order confirmedAt(Instant confirmed) {
        Order o = new Order();
        o.setPickupWindow(new PickupWindow(END.minus(Duration.ofHours(3)), END));
        o.setConfirmedAt(confirmed);
        return o;
    }

    @Test
    void remindsHalfAnHourBeforeTheEnd() {
        assertEquals(Duration.ofMinutes(30), OrderService.PICKUP_REMINDER);
    }

    @Test
    void ordersConfirmedEarlierAreReminded() {
        assertTrue(OrderService.needsReminder(confirmedAt(END.minus(Duration.ofHours(2)))));
        assertTrue(OrderService.needsReminder(confirmedAt(END.minus(Duration.ofMinutes(31)))));
    }

    @Test
    void ordersConfirmedInTheLastHalfHourAreNot() {
        assertFalse(OrderService.needsReminder(confirmedAt(END.minus(Duration.ofMinutes(30)))));
        assertFalse(OrderService.needsReminder(confirmedAt(END.minus(Duration.ofMinutes(5)))));
        assertFalse(OrderService.needsReminder(confirmedAt(null)));
    }
}
