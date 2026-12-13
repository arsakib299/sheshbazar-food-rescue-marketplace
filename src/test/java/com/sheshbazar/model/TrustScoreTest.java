package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrustScoreTest {

    @Test
    void newShopsHaveNoScoreYet() {
        assertFalse(new TrustScore(4, 4, 5.0, 0, 0).isKnown());
        assertTrue(new TrustScore(5, 0, 0, 0, 0).isKnown());
    }

    @Test
    void oneRatingNeverDecidesTheScore() {
        int onePerfect = new TrustScore(10, 1, 5.0, 0, 0).getRatingPart();
        int oneBad = new TrustScore(10, 1, 1.0, 0, 0).getRatingPart();
        assertEquals(83, onePerfect, "(5 + 4 x 5) / 6 = 4.17 of 5");
        assertEquals(70, oneBad);
        assertTrue(new TrustScore(100, 60, 4.9, 0, 0).getRatingPart() > 95, "many good ratings do count");
    }

    @Test
    void onlyUnsolvedProblemsLowerTheScore() {
        TrustScore none = new TrustScore(30, 20, 4.6, 0, 0);
        assertEquals(none.getScore(), new TrustScore(30, 20, 4.6, 0, 7).getScore(), "solved problems cost nothing");
        assertEquals(80, new TrustScore(30, 20, 4.6, 1, 0).getProblemPart());
        assertTrue(new TrustScore(300, 20, 4.6, 1, 0).getProblemPart() > 95, "one case weighs less in a busy shop");
        assertEquals(0, new TrustScore(5, 20, 4.6, 10, 0).getProblemPart(), "never below zero");
    }

    @Test
    void levelsFollowTheScore() {
        assertEquals(TrustScore.Level.EXCELLENT, new TrustScore(80, 50, 4.8, 0, 0).getLevel());
        assertEquals(TrustScore.Level.GOOD, new TrustScore(6, 0, 0, 0, 0).getLevel(), "nothing known yet: 88");
        assertEquals(TrustScore.Level.LOW, new TrustScore(10, 20, 2.0, 4, 0).getLevel());
    }

    @Test
    void casesMoveOnlyForward() {
        assertTrue(IssueStatus.OPEN.canTransitionTo(IssueStatus.ANSWERED));
        assertFalse(IssueStatus.OPEN.canTransitionTo(IssueStatus.UPHELD), "the shop gets the first chance");
        for (IssueStatus s : IssueStatus.values()) {
            assertEquals(s.isOpen(), !s.allowedNext().isEmpty(), s.name());
        }
    }
}
