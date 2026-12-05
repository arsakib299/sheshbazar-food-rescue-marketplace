package com.sheshbazar.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReferralServiceTest {

    @Test
    void codesAreSevenUnambiguousCharacters() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            String c = ReferralService.newCode();
            assertEquals(ReferralService.CODE_LENGTH, c.length());
            assertTrue(c.matches("[A-HJKMNP-Z2-9]+"), c);
            seen.add(c);
        }
        assertTrue(seen.size() > 1990, "codes are random");
    }

    @Test
    void typedCodesAreNormalized() {
        assertEquals("AB3CD7E", ReferralService.normalize(" ab3-cd7e "));
        assertNull(ReferralService.normalize("AB3CD7"), "too short");
        assertNull(ReferralService.normalize("AB0CD7E"), "0 is never used");
        assertNull(ReferralService.normalize("../../x"));
        assertNull(ReferralService.normalize(null));
    }
}
