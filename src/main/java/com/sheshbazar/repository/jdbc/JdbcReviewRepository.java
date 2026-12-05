package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ReviewRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class JdbcReviewRepository extends JdbcSupport implements ReviewRepository {
    private static final String SELECT = """
            SELECT r.order_id, r.rating, r.comment, r.created_at, u.full_name
            FROM shop_reviews r JOIN users u ON u.id = r.customer_id
            """;

    public JdbcReviewRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public void insert(long orderId, long shopId, long customerId, int rating, String comment, Instant at) {
        update("INSERT INTO shop_reviews (order_id, shop_id, customer_id, rating, comment, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                orderId, shopId, customerId, rating, comment, at);
    }

    @Override
    public Optional<Review> findByOrder(long orderId) {
        return queryOne(SELECT + " WHERE r.order_id = ?", JdbcReviewRepository::map, orderId);
    }

    @Override
    public Map<Long, Rating> ratings(Collection<Long> shopIds) {
        Map<Long, Rating> byShop = new HashMap<>();
        if (shopIds.isEmpty()) {
            return byShop;
        }
        // Ids are numbers from our own queries, so joining them into the IN list is safe.
        String in = shopIds.stream().distinct().map(String::valueOf).collect(Collectors.joining(","));
        query("SELECT shop_id, AVG(rating) AS avg_rating, COUNT(*) AS n FROM shop_reviews WHERE shop_id IN (" + in
                        + ") GROUP BY shop_id",
                rs -> byShop.put(rs.getLong("shop_id"), new Rating(rs.getDouble("avg_rating"), rs.getInt("n"))));
        return byShop;
    }

    @Override
    public List<Review> latest(long shopId, int limit) {
        return query(SELECT + " WHERE r.shop_id = ? ORDER BY r.created_at DESC LIMIT ?", JdbcReviewRepository::map, shopId, limit);
    }

    private static Review map(ResultSet rs) throws SQLException {
        String full = rs.getString("full_name");
        String first = full == null ? "" : full.trim().split("\\s+")[0];
        return new Review(rs.getLong("order_id"), rs.getInt("rating"), rs.getString("comment"), first, instant(rs, "created_at"));
    }
}
