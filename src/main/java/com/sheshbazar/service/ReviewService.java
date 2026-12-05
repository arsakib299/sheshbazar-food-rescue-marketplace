package com.sheshbazar.service;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.repository.ReviewRepository;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Ratings and reviews. Only the customer who collected an order can rate it, once, within {@link #WINDOW} of the
 * pickup, so every review comes from a real purchase. The shop is notified.
 */
public class ReviewService {
    static final Duration WINDOW = Duration.ofDays(14);
    static final int MAX_COMMENT = 300;

    private final ReviewRepository reviews;
    private final OrderService orders;
    private final ShopService shopService;
    private final Notifier notifier;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, OrderService orders, ShopService shopService, Notifier notifier, Clock clock) {
        this.reviews = reviews;
        this.orders = orders;
        this.shopService = shopService;
        this.notifier = notifier;
        this.clock = clock;
    }

    public Optional<ReviewRepository.Review> reviewOf(long orderId) {
        return reviews.findByOrder(orderId);
    }

    /** True when the customer may still rate this order (collected, not yet rated, within the window). */
    public boolean canReview(Order order) {
        return eligible(order, clock.instant()) && reviews.findByOrder(order.getId()).isEmpty();
    }

    static boolean eligible(Order order, Instant now) {
        return order.getStatus() == OrderStatus.COMPLETED && order.getCompletedAt() != null
                && !now.isAfter(order.getCompletedAt().plus(WINDOW));
    }

    public void submit(long customerId, long orderId, String ratingValue, String commentValue) {
        int rating = parseRating(ratingValue);
        String comment = commentValue == null ? "" : commentValue.trim();
        if (comment.length() > MAX_COMMENT) {
            throw ValidationException.of("comment", "validation.tooLong");
        }
        Order order = orders.ownOrder(customerId, orderId);
        if (!eligible(order, clock.instant())) {
            throw new BusinessException("review.notAllowed");
        }
        if (reviews.findByOrder(orderId).isPresent()) {
            throw new BusinessException("review.already");
        }
        reviews.insert(orderId, order.getShopId(), customerId, rating, comment.isEmpty() ? null : comment, clock.instant());
        long sellerId = shopService.shopById(order.getShopId()).getSellerId();
        notifier.send(sellerId, "notify.newReview", "/shop?id=" + order.getShopId(), rating, orderId);
    }

    static int parseRating(String value) {
        try {
            int r = Integer.parseInt(value == null ? "" : value.trim());
            if (r >= 1 && r <= 5) {
                return r;
            }
        } catch (NumberFormatException ignored) {
            // falls through
        }
        throw ValidationException.of("rating", "review.ratingRequired");
    }
}
