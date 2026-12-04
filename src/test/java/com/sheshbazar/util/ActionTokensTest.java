package com.sheshbazar.util;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTokensTest {
    private static final Instant T0 = Instant.parse("2026-12-05T06:00:00Z");
    private static final byte[] KEY = ActionTokens.keyFrom("test-secret");

    private static ActionTokens at(Instant now) {
        return new ActionTokens(KEY, Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void aFreshTokenNamesItsSeller() {
        String t = at(T0).create("approve-seller", 42, Duration.ofDays(7));
        assertEquals(42, at(T0.plus(Duration.ofDays(6))).verify("approve-seller", t).getAsLong());
    }

    @Test
    void expiredForgedOrRetargetedTokensAreRefused() {
        String t = at(T0).create("approve-seller", 42, Duration.ofDays(7));
        assertTrue(at(T0.plus(Duration.ofDays(7))).verify("approve-seller", t).isEmpty(), "expired");
        assertTrue(at(T0).verify("delete-seller", t).isEmpty(), "other action");
        assertTrue(at(T0).verify("approve-seller", t.replaceFirst("^42\\.", "43.")).isEmpty(), "other seller");
        String[] p = t.split("\\.");
        long later = Long.parseLong(p[1]) + 86400;
        assertTrue(at(T0).verify("approve-seller", p[0] + "." + later + "." + p[2]).isEmpty(), "extended expiry");
        assertTrue(new ActionTokens(ActionTokens.keyFrom("other"), Clock.fixed(T0, ZoneOffset.UTC))
                .verify("approve-seller", t).isEmpty(), "other server secret");
        assertTrue(at(T0).verify("approve-seller", "junk").isEmpty());
        assertTrue(at(T0).verify("approve-seller", null).isEmpty());
    }
}
