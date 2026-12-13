package com.sheshbazar.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What customers read as the expiry: the time left, and the date too when it is far away. */
class ItemExpiryTextTest {
    private static final Instant NOW = Instant.parse("2026-12-13T14:00:00Z");

    private static String text(Duration left, String lang) {
        return ViewFunctions.left(NOW, NOW.plus(left), lang);
    }

    @Test
    void moreThanTenDaysShowsTheDateToo() {
        Instant end = Instant.parse("2026-12-30T17:59:00Z");
        assertTrue(ViewFunctions.far(NOW, end));
        assertEquals("30 December 2026", ViewFunctions.day(end, "en"));
        assertEquals("৩০ ডিসেম্বর ২০২৬", ViewFunctions.day(end, "bn"));
        assertEquals("17 days 3 hours left", ViewFunctions.left(NOW, end, "en"));
        assertEquals("আর ১৭ দিন ৩ ঘণ্টা", ViewFunctions.left(NOW, end, "bn"));
        assertFalse(ViewFunctions.far(NOW, NOW.plus(Duration.ofDays(10))));
    }

    @Test
    void theTimeLeftInWords() {
        assertEquals("১ঘ ০৭মি", ViewFunctions.digits("1ঘ 07মি", "bn"));
        assertEquals("1h 07m", ViewFunctions.digits("1h 07m", "en"));
        assertEquals("365 days left", text(Duration.ofDays(365), "en"));
        assertEquals("10 days left", text(Duration.ofDays(10), "en"));
        assertEquals("1 day 1 hour left", text(Duration.ofHours(25), "en"));
        assertEquals("আর ৫ ঘণ্টা ৪৯ মিনিট", text(Duration.ofMinutes(349), "bn"));
        assertEquals("40 minutes left", text(Duration.ofMinutes(40), "en"));
        assertEquals("", text(Duration.ofMinutes(-1), "en"));
    }
}
