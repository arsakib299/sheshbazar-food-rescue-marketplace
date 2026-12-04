package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpServiceTest {
    private static final Instant T0 = Instant.parse("2026-12-04T06:00:00Z");

    private final List<String> sent = new ArrayList<>();
    private Instant now = T0;
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    };
    private final OtpService otp = new OtpService((userId, key, link, args) -> sent.add(String.valueOf(args[0])), clock, false);

    @Test
    void theCodeStaysPendingUntilItIsUsedOrExpires() {
        assertFalse(otp.hasPending(7));
        assertNull(otp.issue(7), "outside dev mode the code is never returned to the page");
        assertEquals(1, sent.size());
        assertTrue(otp.hasPending(7), "coming back to the page keeps the code box");

        now = T0.plus(Duration.ofMinutes(4));
        assertTrue(otp.verify(7, sent.get(0)));
        assertFalse(otp.hasPending(7), "a used code is gone");
    }

    @Test
    void anExpiredOrOverTriedCodeIsNoLongerPending() {
        otp.issue(7);
        now = T0.plus(Duration.ofMinutes(6));
        assertFalse(otp.hasPending(7));

        otp.issue(8);
        for (int i = 0; i < 5; i++) {
            assertFalse(otp.verify(8, "wrong!"));
        }
        assertFalse(otp.hasPending(8));
    }
}
