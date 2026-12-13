package com.sheshbazar.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What customers read as the expiry: the time left, and the date too when it is far away. */
class ItemExpiryTextTest {
    private static final Instant NOW = Instant.parse("2026-12-13T14:00:00Z");

    private static String text(Duration left, String lang) {
        return ViewFunctions.expiry(NOW, NOW.plus(left), lang);
    }

    @Test
    void moreThanTenDaysShowsTheDateAndTheTimeLeft() {
        assertEquals("30 December 2026 (17 days 3 hours left)", ViewFunctions.expiry(NOW, Instant.parse("2026-12-30T17:59:00Z"), "en"));
        assertEquals("৩০ ডিসেম্বর ২০২৬ (আর ১৭ দিন ৩ ঘণ্টা)", ViewFunctions.expiry(NOW, Instant.parse("2026-12-30T17:59:00Z"), "bn"));
        assertEquals("13 December 2027 (365 days left)", text(Duration.ofDays(365), "en"));
    }

    @Test
    void tenDaysOrLessShowsTheTimeLeft() {
        assertEquals("10 days left", text(Duration.ofDays(10), "en"));
        assertEquals("1 day 1 hour left", text(Duration.ofHours(25), "en"));
        assertEquals("আর ৫ ঘণ্টা ৪৯ মিনিট", text(Duration.ofMinutes(349), "bn"));
        assertEquals("40 minutes left", text(Duration.ofMinutes(40), "en"));
        assertEquals("", text(Duration.ofMinutes(-1), "en"));
    }
}
