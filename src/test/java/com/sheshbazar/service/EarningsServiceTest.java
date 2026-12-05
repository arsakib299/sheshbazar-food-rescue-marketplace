package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EarningsServiceTest {

    @Test
    void ratesFromZeroToThirtyWithOneDecimalAreAccepted() {
        assertEquals("10", EarningsService.parsePercent("10").toPlainString());
        assertEquals("7.5", EarningsService.parsePercent(" 7.5 ").toPlainString());
        assertEquals("0", EarningsService.parsePercent("0").toPlainString());
        assertEquals("30", EarningsService.parsePercent("30.0").toPlainString());
        for (String bad : new String[] {"-1", "31", "7.25", "abc", "", null}) {
            assertThrows(ValidationException.class, () -> EarningsService.parsePercent(bad), String.valueOf(bad));
        }
    }

    @Test
    void monthsRunMidnightToMidnightBangladeshTime() {
        // 1 December 00:00 in Dhaka (UTC+6) is 30 November 18:00 UTC.
        assertEquals(Instant.parse("2026-11-30T18:00:00Z"), EarningsService.start(YearMonth.of(2026, 12)));
        assertEquals(Instant.parse("2026-12-31T18:00:00Z"), EarningsService.end(YearMonth.of(2026, 12)));
    }

    @Test
    void theMonthPickerNeverGoesIntoTheFuture() {
        // 4 December 20:00 UTC is already 5 December in Dhaka, still December.
        Clock clock = Clock.fixed(Instant.parse("2026-12-04T20:00:00Z"), ZoneOffset.UTC);
        EarningsService s = new EarningsService(null, null, null, null, null, null, clock);
        assertEquals(YearMonth.of(2026, 12), s.month(null));
        assertEquals(YearMonth.of(2026, 11), s.month("2026-11"));
        assertEquals(YearMonth.of(2026, 12), s.month("2027-03"), "future months show the current month");
        assertEquals(YearMonth.of(2026, 12), s.month("not-a-month"));
        assertEquals(12, s.recentMonths().size());
        assertEquals(YearMonth.of(2026, 1), s.recentMonths().get(11));
    }

    @Test
    void whatIsLeftAfterARecordedPaymentNeverGoesNegative() {
        var due = com.sheshbazar.model.Money.of("90");
        assertEquals(due, EarningsService.remaining(due, null));
        var paid60 = new com.sheshbazar.repository.CommissionPaymentRepository.Payment(1, YearMonth.of(2026, 12),
                com.sheshbazar.model.Money.of("60"), Instant.EPOCH, null);
        assertEquals(com.sheshbazar.model.Money.of("30"), EarningsService.remaining(due, paid60));
        var paid100 = new com.sheshbazar.repository.CommissionPaymentRepository.Payment(1, YearMonth.of(2026, 12),
                com.sheshbazar.model.Money.of("100"), Instant.EPOCH, null);
        assertEquals(com.sheshbazar.model.Money.ZERO, EarningsService.remaining(due, paid100));
    }

    @Test
    void thirtyDayChartFillsEmptyDaysAndScalesToTheBusiestDay() {
        java.time.LocalDate first = java.time.LocalDate.of(2026, 11, 6);
        java.time.LocalDate last = first.plusDays(29);
        var byDate = java.util.Map.of(
                first.plusDays(3), new com.sheshbazar.repository.EarningsRepository.Day(first.plusDays(3), 2, com.sheshbazar.model.Money.of("200")),
                last, new com.sheshbazar.repository.EarningsRepository.Day(last, 1, com.sheshbazar.model.Money.of("50")));
        var bars = EarningsService.bars(first, last, byDate);
        assertEquals(30, bars.size());
        assertEquals(first, bars.get(0).date());
        assertEquals(0, bars.get(0).orders());
        assertEquals(100, bars.get(3).percent(), "busiest day is full height");
        assertEquals(25, bars.get(29).percent());
        assertEquals(25, bars.get(29).getStep());
        assertEquals(5, new EarningsService.DayBar(first, 1, com.sheshbazar.model.Money.of("1"), 1).getStep(), "a sale always shows");
        assertEquals("6/11", bars.get(0).getLabel());
    }
}
