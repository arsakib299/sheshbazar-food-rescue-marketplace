package com.sheshbazar.service;

import com.sheshbazar.model.Money;
import com.sheshbazar.repository.BoxScheduleRepository.Schedule;
import com.sheshbazar.util.TimeUtil;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoxScheduleServiceTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 5);

    private static Schedule schedule(LocalTime start, LocalTime end, LocalDate lastListed) {
        return new Schedule(1, 7, "Evening Bread Box", "Assorted", "BAKERY", "BAKERY", Money.of("150"), Money.of("400"), 5,
                start, end, true, lastListed, "VEGETARIAN,MILK");
    }

    /** An instant at a Bangladesh wall-clock time on DAY. */
    private static Instant at(int hour, int minute) {
        return ZonedDateTime.of(DAY.atTime(hour, minute), TimeUtil.DHAKA).toInstant();
    }

    @Test
    void listedThreeHoursBeforePickupAndOnlyOnceADay() {
        Schedule s = schedule(LocalTime.of(19, 0), LocalTime.of(22, 0), DAY.minusDays(1));
        assertTrue(BoxScheduleService.dueWindow(s, at(15, 59)).isEmpty(), "too early");
        var w = BoxScheduleService.dueWindow(s, at(16, 0)).orElseThrow();
        assertEquals(DAY, w.day());
        assertEquals(at(19, 0), w.start());
        assertEquals(at(22, 0), w.end());
        Schedule listedToday = schedule(LocalTime.of(19, 0), LocalTime.of(22, 0), DAY);
        assertTrue(BoxScheduleService.dueWindow(listedToday, at(17, 0)).isEmpty(), "already listed today");
    }

    @Test
    void noBoxForTodayOnceItIsTooLate() {
        Schedule s = schedule(LocalTime.of(19, 0), LocalTime.of(22, 0), null);
        assertTrue(BoxScheduleService.dueWindow(s, at(21, 29)).isPresent());
        assertTrue(BoxScheduleService.dueWindow(s, at(21, 30)).isEmpty(), "pickup ends within 30 minutes");
    }

    @Test
    void pickupAfterMidnightEndsTheNextDay() {
        Schedule s = schedule(LocalTime.of(22, 0), LocalTime.of(1, 0), null);
        var w = BoxScheduleService.dueWindow(s, at(20, 0)).orElseThrow();
        assertEquals(ZonedDateTime.of(DAY.plusDays(1).atTime(1, 0), TimeUtil.DHAKA).toInstant(), w.end());
    }

    @Test
    void theBoxIsListedWithTheSameTerms() {
        Schedule s = schedule(LocalTime.of(19, 0), LocalTime.of(22, 0), null);
        Map<String, String> f = BoxScheduleService.form(s, BoxScheduleService.dueWindow(s, at(17, 0)).orElseThrow());
        assertEquals("Evening Bread Box", f.get("title"));
        assertEquals("150.00", f.get("boxPrice"));
        assertEquals("400.00", f.get("minValue"));
        assertEquals("5", f.get("count"));
        assertEquals("VEGETARIAN,MILK", f.get("dietaryTags"), "the daily box keeps its diet and allergen tags");
        assertEquals(TimeUtil.toLocalInput(at(19, 0)), f.get("pickupStart"));
        assertEquals(TimeUtil.toLocalInput(at(22, 0)), f.get("pickupEnd"));
    }
}
