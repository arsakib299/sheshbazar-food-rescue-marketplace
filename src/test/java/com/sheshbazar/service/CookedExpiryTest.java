package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.util.FormValidator;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CookedExpiryTest {
    /** 2:00 PM in Dhaka. */
    private static final Instant NOW = Instant.parse("2026-12-13T08:00:00Z");

    private static Instant expiry(String cookedAt, String kept) {
        FormValidator v = new FormValidator();
        Instant until = CatalogService.cookedExpiry(v, Map.of("cookedAt", cookedAt, "keptAs", kept), NOW);
        v.throwIfInvalid();
        return until;
    }

    private static Map<String, String> errors(String cookedAt, String kept) {
        return assertThrows(ValidationException.class, () -> expiry(cookedAt, kept)).getFieldErrors();
    }

    @Test
    void storageDecidesHowLongItIsSafe() {
        Instant cooked = NOW.minus(Duration.ofHours(1));
        assertEquals(cooked.plus(Duration.ofHours(4)), expiry("2026-12-13T13:00", "ROOM"));
        assertEquals(cooked.plus(Duration.ofHours(6)), expiry("2026-12-13T13:00", "FRIED"));
        assertEquals(cooked.plus(Duration.ofHours(24)), expiry("2026-12-13T13:00", "FRIDGE"));
    }

    @Test
    void foodPastItsSafeTimeOrCookedInTheFutureIsRefused() {
        assertEquals("cooked.late", errors("2026-12-13T11:00", "ROOM").get("cookedAt"));
        assertEquals("cooked.late", errors("2026-12-12T13:00", "FRIDGE").get("cookedAt"));
        assertEquals("cooked.future", errors("2026-12-13T15:00", "ROOM").get("cookedAt"));
        assertTrue(errors("2026-12-13T13:00", "").containsKey("keptAs"));
    }

    @Test
    void shopCanMoveTheTimeByUpToTwoHours() {
        Instant cooked = NOW.minus(Duration.ofHours(1));
        assertEquals(cooked.plus(Duration.ofHours(6)), adjusted("120"));
        assertEquals(cooked.plus(Duration.ofMinutes(210)), adjusted("-30"));
        assertEquals(cooked.plus(Duration.ofHours(4)), adjusted(""));
        for (String bad : new String[]{"121", "-600", "x"}) {
            assertTrue(assertThrows(ValidationException.class, () -> adjusted(bad)).getFieldErrors().containsKey("keptAdjust"));
        }
        // Two hours less leaves only one hour, which is too short to sell.
        assertEquals("cooked.late", assertThrows(ValidationException.class, () -> adjusted("-120")).getFieldErrors().get("cookedAt"));
    }

    private static Instant adjusted(String minutes) {
        FormValidator v = new FormValidator();
        Instant until = CatalogService.cookedExpiry(v,
                Map.of("cookedAt", "2026-12-13T13:00", "keptAs", "ROOM", "keptAdjust", minutes), NOW);
        v.throwIfInvalid();
        return until;
    }

    @Test
    void onlyTheExactChoiceOrAFormWithoutCookingTimeUsesTheExpiryField() {
        assertFalse(CatalogService.usesCookingTime(Map.of("cookedAt", "2026-12-13T13:00", "keptAs", "EXACT")));
        assertFalse(CatalogService.usesCookingTime(Map.of("expiryAt", "2026-12-14T13:00")));
        assertTrue(CatalogService.usesCookingTime(Map.of("cookedAt", "2026-12-13T13:00", "keptAs", "")));
    }

    @Test
    void shopCanTypeTheHoursItself() {
        FormValidator v = new FormValidator();
        assertEquals(NOW.plus(Duration.ofHours(10)), CatalogService.ownHours(v, Map.of("keptAs", "EXACT", "keptHours", "10"), NOW));
        assertEquals(NOW.plus(Duration.ofHours(72)), CatalogService.ownHours(v, Map.of("keptAs", "EXACT", "keptHours", " 72 "), NOW));
        v.throwIfInvalid();
        for (String bad : new String[]{"", "1", "73", "-5", "2.5", "x"}) {
            FormValidator w = new FormValidator();
            CatalogService.ownHours(w, Map.of("keptAs", "EXACT", "keptHours", bad), NOW);
            assertEquals("cooked.hoursRange", assertThrows(ValidationException.class, w::throwIfInvalid).getFieldErrors().get("keptHours"), bad);
        }
        assertFalse(CatalogService.usesOwnHours(Map.of("keptAs", "ROOM", "keptHours", "")));
    }
}
