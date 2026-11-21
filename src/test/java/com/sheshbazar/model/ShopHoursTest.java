package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopHoursTest {
    private static Instant dhaka(int hour, int minute) {
        return ZonedDateTime.of(2026, 11, 21, hour, minute, 0, 0, ZoneId.of("Asia/Dhaka")).toInstant();
    }

    private static Shop shop(String opens, String closes) {
        Shop s = new Shop();
        s.setOpensAt(opens == null ? null : LocalTime.parse(opens));
        s.setClosesAt(closes == null ? null : LocalTime.parse(closes));
        return s;
    }

    @Test
    void dayHoursIncludeOpeningMinuteAndExcludeClosingMinute() {
        Shop s = shop("09:00", "21:00");
        assertFalse(s.isOpenAt(dhaka(8, 59)));
        assertTrue(s.isOpenAt(dhaka(9, 0)));
        assertTrue(s.isOpenAt(dhaka(20, 59)));
        assertFalse(s.isOpenAt(dhaka(21, 0)));
        assertFalse(s.isOvernight());
    }

    @Test
    void overnightHoursCrossMidnight() {
        Shop s = shop("18:00", "02:00");
        assertTrue(s.isOvernight());
        assertTrue(s.isOpenAt(dhaka(23, 30)));
        assertTrue(s.isOpenAt(dhaka(1, 59)));
        assertFalse(s.isOpenAt(dhaka(2, 0)));
        assertFalse(s.isOpenAt(dhaka(12, 0)));
    }

    @Test
    void usesBangladeshTimeNotUtc() {
        // 03:30 UTC is 09:30 in Dhaka.
        assertEquals(Boolean.TRUE, shop("09:00", "10:00").isOpenAt(Instant.parse("2026-11-21T03:30:00Z")));
    }

    @Test
    void noHoursMeansUnknown() {
        assertNull(shop(null, null).isOpenAt(dhaka(12, 0)));
        assertFalse(shop("09:00", null).hasHours());
    }
}
