package com.sheshbazar.service;

import com.sheshbazar.repository.OnboardingRepository.Progress;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The new-shop checklist: progress, the next step to highlight and the deal step that waits for verification. */
class OnboardingServiceTest {

    @Test
    void newShopStartsWithTheLogo() {
        OnboardingService.Checklist c = OnboardingService.checklist(new Progress(false, false, false, false, false, false), true);
        assertEquals(6, c.getTotal());
        assertEquals(0, c.getDone());
        assertEquals("logo", c.getNextKey());
        assertFalse(c.isComplete());
    }

    @Test
    void progressAndNextStep() {
        OnboardingService.Checklist c = OnboardingService.checklist(new Progress(true, true, true, false, false, false), true);
        assertEquals(3, c.getDone());
        assertEquals(50, c.getPercent());
        assertEquals("deal", c.getNextKey());
    }

    @Test
    void dealWaitsForVerificationAndIsSkippedAsNextStep() {
        OnboardingService.Checklist c = OnboardingService.checklist(new Progress(true, true, true, false, false, false), false);
        assertTrue(c.getSteps().get(3).isWaiting());
        assertEquals("phone", c.getNextKey());
    }

    @Test
    void completeWhenEverythingIsDone() {
        OnboardingService.Checklist c = OnboardingService.checklist(new Progress(true, true, true, true, true, true), true);
        assertTrue(c.isComplete());
        assertNull(c.getNextKey());
        assertEquals(100, c.getPercent());
    }
}
