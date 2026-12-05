package com.sheshbazar.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Ratings and reviews customers left after collecting an order. */
public interface ReviewRepository {

    /** One review as shown on a shop page (the reviewer's first name only). */
    record Review(long orderId, int rating, String comment, String reviewerName, Instant createdAt) {
        public int getRating() {
            return rating;
        }

        public String getComment() {
            return comment;
        }

        public String getReviewerName() {
            return reviewerName;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }

    /** Average rating and number of reviews of a shop. */
    record Rating(double average, int count) {
    }

    void insert(long orderId, long shopId, long customerId, int rating, String comment, Instant at);

    Optional<Review> findByOrder(long orderId);

    /** Ratings of the given shops (shops without reviews are left out). */
    Map<Long, Rating> ratings(Collection<Long> shopIds);

    /** Newest reviews of a shop. */
    List<Review> latest(long shopId, int limit);
}
