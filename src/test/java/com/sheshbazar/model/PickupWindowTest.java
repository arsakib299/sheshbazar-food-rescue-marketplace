package com.sheshbazar.model;

import com.sheshbazar.util.TimeUtil;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pickup windows are full Dhaka date-times: validity is decided on instants, never on clock times alone. */
class PickupWindowTest {
    private static Instant dhaka(String localDateTime) {
        return TimeUtil.parseLocalInput(localDateTime).orElseThrow();
    }

    @Test
    void dhakaInputIsStoredAsTheRightUtcInstant() {
        assertEquals(Instant.parse("2026-11-21T08:00:00Z"), dhaka("2026-11-21T14:00"));
        assertEquals(Instant.parse("2026-11-21T18:30:00Z"), dhaka("2026-11-22T00:30"));
    }

    /** The QA report: ordered 22 Nov 8:25 AM, window 21 Nov 2:00 PM – 22 Nov 10:30 AM. */
    @Test
    void overnightWindowIsOpenUntilItsNextDayEnd() {
        PickupWindow w = new PickupWindow(dhaka("2026-11-21T14:00"), dhaka("2026-11-22T10:30"));
        assertTrue(w.contains(dhaka("2026-11-22T08:25")), "10:30 on the 22nd has not passed yet");
        assertFalse(w.hasEnded(dhaka("2026-11-22T10:29")));
        assertTrue(w.hasEnded(dhaka("2026-11-22T10:30")));
        assertTrue(w.hasEnded(dhaka("2026-11-23T08:25")), "a clock time alone must never reopen it a day later");
        assertEquals("21 Nov, 2:00 PM – 22 Nov, 10:30 AM", TimeUtil.formatWindow(w.getStart(), w.getEnd()));
        assertEquals("22 Nov, 10:30 AM", TimeUtil.formatWindowEnd(w.getStart(), w.getEnd()), "two-line seller layout");
        assertEquals("8:30 PM", TimeUtil.formatWindowEnd(dhaka("2026-11-22T14:00"), dhaka("2026-11-22T20:30")));
    }

    @Test
    void sameDayWindowShowsOneDate() {
        PickupWindow w = new PickupWindow(dhaka("2026-11-22T14:00"), dhaka("2026-11-22T20:30"));
        assertEquals("22 Nov, 2:00 PM – 8:30 PM", TimeUtil.formatWindow(w.getStart(), w.getEnd()));
        assertFalse(w.contains(dhaka("2026-11-22T13:59")), "not started yet");
        assertTrue(w.contains(dhaka("2026-11-22T14:00")));
        assertTrue(w.hasEnded(dhaka("2026-11-22T20:30")));
    }

    /** 11 PM – 1 AM Dhaka is the same UTC day (17:00–19:00 Z) but two Dhaka days, so both dates are shown. */
    @Test
    void midnightIsDecidedInBangladeshTime() {
        PickupWindow w = new PickupWindow(dhaka("2026-11-21T23:00"), dhaka("2026-11-22T01:00"));
        assertEquals("21 Nov, 11:00 PM – 22 Nov, 1:00 AM", TimeUtil.formatWindow(w.getStart(), w.getEnd()));
        // 6 AM – noon Dhaka spans midnight in UTC (00:00 – 06:00 Z) yet is one Dhaka day.
        assertEquals("22 Nov, 6:00 AM – 12:00 PM",
                TimeUtil.formatWindow(dhaka("2026-11-22T06:00"), dhaka("2026-11-22T12:00")));
    }

    @Test
    void endBeforeStartIsRejected() {
        // Same date with an earlier end time is not silently moved to the next day: the seller sets the end date.
        assertThrows(IllegalArgumentException.class,
                () -> new PickupWindow(dhaka("2026-11-21T14:00"), dhaka("2026-11-21T10:30")));
    }
}
