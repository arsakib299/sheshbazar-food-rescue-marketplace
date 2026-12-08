package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** "How was your food?": a few hours after pickup, and never at night in Bangladesh. */
class ReviewPromptTest {

    @Test
    void asksAFewHoursAfterPickupForUpToTwoDays() {
        assertEquals(Duration.ofHours(3), OrderService.REVIEW_PROMPT_AFTER);
        assertEquals(Duration.ofDays(2), OrderService.REVIEW_PROMPT_UNTIL);
    }

    @Test
    void sendsOnlyInTheDaytimeInDhaka() {
        // Dhaka is UTC+6: 03:00Z = 09:00, 15:59Z = 21:59, 16:00Z = 22:00.
        assertTrue(OrderService.promptHours(Instant.parse("2026-12-09T03:00:00Z")));
        assertTrue(OrderService.promptHours(Instant.parse("2026-12-09T15:59:00Z")));
        assertFalse(OrderService.promptHours(Instant.parse("2026-12-09T16:00:00Z")));
        assertFalse(OrderService.promptHours(Instant.parse("2026-12-09T20:00:00Z")), "02:00 at night");
        assertFalse(OrderService.promptHours(Instant.parse("2026-12-09T02:59:00Z")), "08:59 in the morning");
    }
}
