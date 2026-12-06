package com.sheshbazar.service;

import com.sheshbazar.model.Money;
import com.sheshbazar.repository.WeeklyReportRepository.Week;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sellers' weekly report: when it is due, who can get it and what the e-mail says. */
class WeeklyReportServiceTest {

    @Test
    void dueFromMondayNineInTheMorningBangladeshTime() {
        // Monday 7 Dec 2026, 08:59 in Dhaka (02:59 UTC): not yet.
        assertNull(WeeklyReportService.reportedWeek(Instant.parse("2026-12-07T02:59:00Z")));
        // 09:00 in Dhaka: last week (Mon 30 Nov - Sun 6 Dec).
        assertEquals(LocalDate.of(2026, 11, 30), WeeklyReportService.reportedWeek(Instant.parse("2026-12-07T03:00:00Z")));
        // Later in the week (a sleeping server woke up on Wednesday): still last week's report.
        assertEquals(LocalDate.of(2026, 11, 30), WeeklyReportService.reportedWeek(Instant.parse("2026-12-09T12:00:00Z")));
        // Sunday 6 Dec, 23:30 in Dhaka (17:30 UTC): the week before that.
        assertEquals(LocalDate.of(2026, 11, 23), WeeklyReportService.reportedWeek(Instant.parse("2026-12-06T17:30:00Z")));
    }

    @Test
    void weekStartsAtMidnightInDhaka() {
        assertEquals(Instant.parse("2026-11-29T18:00:00Z"), WeeklyReportService.start(LocalDate.of(2026, 11, 30)));
    }

    @Test
    void demoAndReservedAddressesNeverGetMail() {
        assertTrue(WeeklyReportService.deliverable("owner@gmail.com"));
        assertTrue(WeeklyReportService.deliverable("shop@bakery.com.bd"));
        assertFalse(WeeklyReportService.deliverable("seller@sheshbazar.test"));
        assertFalse(WeeklyReportService.deliverable("a@example.com"));
        assertFalse(WeeklyReportService.deliverable("a@shop.invalid"));
        assertFalse(WeeklyReportService.deliverable("no-at-sign"));
        assertFalse(WeeklyReportService.deliverable(null));
    }

    @Test
    void trendAgainstTheWeekBefore() {
        assertEquals("+25% vs the week before", WeeklyReportService.trend(Money.of(500), Money.of(400)));
        assertEquals("-50% vs the week before", WeeklyReportService.trend(Money.of(200), Money.of(400)));
        assertEquals("same as the week before", WeeklyReportService.trend(Money.of(400), Money.of(400)));
        assertEquals("", WeeklyReportService.trend(Money.of(400), Money.ZERO));
    }

    @Test
    void mailShowsTheWeekAndEscapesTheShopName() {
        Week w = new Week(3, 5, Money.of(600), Money.of(450), Money.of(30), 1);
        String[] m = WeeklyReportService.mail("Ruchi <Kitchen>", LocalDate.of(2026, 11, 30), w, Money.of(400), 0,
                "https://x/seller/earnings", "https://x/seller/products", "https://x/unsubscribe?t=a&b");
        assertTrue(m[0].startsWith("Ruchi <Kitchen>: 3 order(s), ৳600 last week"));
        assertTrue(m[1].contains("30 Nov – 6 Dec 2026"));
        assertTrue(m[1].contains("You keep / আপনার আয়: ৳570"));
        assertTrue(m[1].contains("5 item(s) · ~13 kg CO₂e"));
        assertTrue(m[1].contains("+50% vs the week before"));
        assertTrue(m[1].contains("1 order(s) were not collected"));
        assertTrue(m[1].contains("You have no live deals right now"));
        assertTrue(m[2].contains("Ruchi &lt;Kitchen&gt;"));
        assertFalse(m[2].contains("<Kitchen>"));
        assertTrue(m[2].contains("https://x/unsubscribe?t=a&amp;b"));
        assertTrue(m[2].contains("List a deal"));
    }

    @Test
    void quietWeekWithLiveDealsHasNoNudgeButton() {
        Week w = new Week(0, 0, Money.ZERO, Money.ZERO, Money.ZERO, 0);
        String[] m = WeeklyReportService.mail("Shop", LocalDate.of(2026, 11, 30), w, Money.ZERO, 2,
                "https://x/e", "https://x/p", "https://x/u");
        assertTrue(m[1].contains("You have 2 live deal(s) right now."));
        assertFalse(m[2].contains("List a deal"));
        assertFalse(m[1].contains("no-show"));
    }
}
