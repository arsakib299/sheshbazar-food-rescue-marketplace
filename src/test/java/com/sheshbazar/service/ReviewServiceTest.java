package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.Shop;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");

    private static Order order(OrderStatus status, Instant completedAt) {
        Order o = new Order();
        o.setStatus(status);
        o.setCompletedAt(completedAt);
        return o;
    }

    @Test
    void onlyCollectedOrdersWithinFourteenDaysCanBeRated() {
        assertTrue(ReviewService.eligible(order(OrderStatus.COMPLETED, NOW.minus(Duration.ofDays(1))), NOW));
        assertTrue(ReviewService.eligible(order(OrderStatus.COMPLETED, NOW.minus(Duration.ofDays(14))), NOW));
        assertFalse(ReviewService.eligible(order(OrderStatus.COMPLETED, NOW.minus(Duration.ofDays(15))), NOW));
        assertFalse(ReviewService.eligible(order(OrderStatus.CONFIRMED, null), NOW), "not collected yet");
        assertFalse(ReviewService.eligible(order(OrderStatus.NO_SHOW, null), NOW));
        assertFalse(ReviewService.eligible(order(OrderStatus.CANCELLED, null), NOW));
    }

    @Test
    void ratingMustBeOneToFiveStars() {
        assertEquals(1, ReviewService.parseRating("1"));
        assertEquals(5, ReviewService.parseRating(" 5 "));
        for (String bad : new String[] {"0", "6", "4.5", "", null, "five"}) {
            assertThrows(ValidationException.class, () -> ReviewService.parseRating(bad), String.valueOf(bad));
        }
    }

    @Test
    void shopShowsItsAverageWithOneDecimal() {
        Shop s = new Shop();
        assertEquals("", s.getRatingText(), "no reviews, no number");
        s.setRating(4.666, 3);
        assertEquals("4.7", s.getRatingText());
        assertEquals(3, s.getRatingCount());
    }
}
