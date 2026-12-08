package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OneTimeCodesTest {
    private static final Instant T0 = Instant.parse("2026-12-05T06:00:00Z");
    private Instant now = T0;
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    };
    private final OneTimeCodes codes = new OneTimeCodes(Duration.ofMinutes(10), 5, Duration.ofSeconds(60), clock);

    @Test
    void aCodeWorksOnceWithinItsValidity() {
        String code = codes.issue(7);
        assertEquals(6, code.length());
        now = T0.plus(Duration.ofMinutes(9));
        assertTrue(codes.verify(7, code));
        assertFalse(codes.verify(7, code), "used codes are gone");
    }

    @Test
    void expiredCodesAndTooManyWrongTriesFail() {
        String code = codes.issue(7);
        now = T0.plus(Duration.ofMinutes(11));
        assertFalse(codes.verify(7, code));

        now = T0.plus(Duration.ofHours(1));
        String other = codes.issue(8);
        for (int i = 0; i < 5; i++) {
            assertFalse(codes.verify(8, "000000".equals(other) ? "111111" : "000000"));
        }
        assertFalse(codes.verify(8, other), "locked after five wrong tries");
    }

    @Test
    void aNewCodeCannotBeRequestedWithinAMinute() {
        String first = codes.issue(7);
        now = T0.plusSeconds(30);
        assertNull(codes.issue(7), "no flooding the inbox");
        assertTrue(codes.verify(7, first), "the first code still works");
        now = T0.plusSeconds(61);
        assertNotNull(codes.issue(7));
    }

    @Test
    void resetEmailIsWrittenInTheReadersLanguage() {
        String[] en = CodeEmail.build("mail.reset", "123456", 10, Locale.ENGLISH);
        assertTrue(en[0].contains("password reset") && en[0].endsWith("123456"));
        assertTrue(en[1].contains("123456") && en[1].contains("10 minutes"));
        assertTrue(en[2].contains("123456"));
        String[] bn = CodeEmail.build("mail.reset", "123456", 10, Locale.forLanguageTag("bn"));
        assertTrue(bn[0].startsWith("শেষবাজার"), bn[0]);
    }

    @Test
    void atMostTenCodesADay() {
        for (int i = 0; i < OneTimeCodes.MAX_ISSUES_PER_DAY; i++) {
            assertTrue(codes.issue(7) != null, "code " + (i + 1));
            now = now.plusSeconds(61);
        }
        assertEquals(null, codes.issue(7), "the 11th code within 24 hours is refused");
        now = T0.plus(Duration.ofHours(24));
        assertTrue(codes.issue(7) != null, "a new day gives new codes");
    }

    @Test
    void twentyWrongTriesADayLockEvenTheRightCode() {
        String code = null;
        for (int i = 0; i < OneTimeCodes.MAX_FAILURES_PER_DAY; i++) {
            if (i % 5 == 0) {
                now = now.plusSeconds(61);
                code = codes.issue(7);
            }
            assertFalse(codes.verify(7, "000000".equals(code) ? "111111" : "000000"));
        }
        now = now.plusSeconds(61);
        assertEquals(null, codes.issue(7), "no new code after 20 wrong tries");
        assertFalse(codes.hasPending(7));
    }
}
