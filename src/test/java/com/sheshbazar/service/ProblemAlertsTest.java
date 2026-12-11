package com.sheshbazar.service;

import com.sheshbazar.service.notification.EmailSender;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProblemAlertsTest {
    private static final Instant T = Instant.parse("2026-12-05T06:00:00Z");

    private static ProblemAlerts alerts() {
        EmailSender on = new EmailSender() {
            @Override
            public boolean send(String to, String subject, String text, String html) {
                return true;
            }

            @Override
            public boolean isEnabled() {
                return true;
            }
        };
        return new ProblemAlerts(on, "admin@example.com", "SheshBazar", Clock.fixed(T, ZoneOffset.UTC));
    }

    @Test
    void theSameProblemIsMailedOncePerHalfHour() {
        ProblemAlerts a = alerts();
        assertTrue(a.allowed("page:/deals:NPE", T));
        assertFalse(a.allowed("page:/deals:NPE", T.plus(Duration.ofMinutes(10))));
        assertTrue(a.allowed("page:/home:NPE", T.plus(Duration.ofMinutes(10))), "a different problem is mailed");
        assertTrue(a.allowed("page:/deals:NPE", T.plus(Duration.ofMinutes(31))));
    }

    @Test
    void atMostTwelveMailsADay() {
        ProblemAlerts a = alerts();
        for (int i = 0; i < ProblemAlerts.DAILY_LIMIT; i++) {
            assertTrue(a.allowed("k" + i, T));
        }
        assertFalse(a.allowed("another", T));
        assertTrue(a.allowed("another", T.plus(Duration.ofDays(1))), "a new day starts a new count");
    }

    @Test
    void mailNamesTheErrorAndOurCodeButNotTheQuery() {
        RuntimeException e = new IllegalStateException("wrapper", new NullPointerException("shop was null"));
        String[] m = alerts().mail("A page crashed (error 500)", "Page: GET /listing", e, T, 3);
        assertTrue(m[0].contains("A page crashed"));
        assertTrue(m[1].contains("java.lang.NullPointerException: shop was null"));
        assertTrue(m[1].contains("12:00:00"), "Bangladesh time");
        assertTrue(m[1].contains("3 more time(s)"));
        assertFalse(m[2].contains("<script"));
    }

    @Test
    void backupMailsDoNotPointToTheRenderLogs() {
        assertTrue(alerts().mail("A page crashed (error 500)", "x", null, T, 0)[1].contains("Render logs"));
        assertFalse(alerts().mail("The daily database backup failed", "x", null, T, 0)[1].contains("Render"));
        assertFalse(alerts().mail("No database backup for 40 hours", "x", null, T, 0)[1].contains("Render"));
    }
}
