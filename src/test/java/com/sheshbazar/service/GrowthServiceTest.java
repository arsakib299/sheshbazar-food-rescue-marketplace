package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Daily counts are summed into Monday-based weeks; bar heights are relative to the busiest week. */
class GrowthServiceTest {
    private static final LocalDate FIRST = LocalDate.of(2026, 9, 21); // a Monday

    @Test
    void sumsDaysIntoWeeks() {
        GrowthService.Series s = GrowthService.series("orders", Map.of(
                FIRST, 2L, FIRST.plusDays(6), 3L,            // week 1: Monday and Sunday
                FIRST.plusDays(7), 10L,                       // week 2 starts on the next Monday
                FIRST.plusWeeks(11).plusDays(2), 4L,          // the current (last) week
                FIRST.minusDays(1), 99L,                      // before the range: ignored
                FIRST.plusWeeks(12), 99L), FIRST);            // after the range: ignored
        assertEquals(GrowthService.WEEKS, s.getPoints().size());
        assertEquals(5, s.getPoints().get(0).getValue());
        assertEquals(10, s.getPoints().get(1).getValue());
        assertEquals(4, s.getThisWeek());
        assertEquals(19, s.getTotal());
        assertEquals(10, s.getMax());
        assertEquals(100, s.getPoints().get(1).getHeightPercent());
        assertEquals(50, s.getPoints().get(0).getHeightPercent());
        assertTrue(s.getPoints().get(11).isCurrent());
        assertEquals("21/9", s.getPoints().get(0).getLabel());
    }

    @Test
    void emptySeriesHasFlatBars() {
        GrowthService.Series s = GrowthService.series("shops", Map.of(), FIRST);
        assertEquals(0, s.getMax());
        assertTrue(s.getPoints().stream().allMatch(p -> p.getHeightPercent() == 0));
    }
}
