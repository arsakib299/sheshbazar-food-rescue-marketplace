package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.GrowthRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JdbcGrowthRepository extends JdbcSupport implements GrowthRepository {
    /** UTC timestamps to Bangladesh dates (UTC+6, no daylight saving). */
    private static final String DAY = "DATE(%s + INTERVAL 6 HOUR)";

    public JdbcGrowthRepository(TransactionManager tx) {
        super(tx);
    }

    private Map<LocalDate, Long> byDay(String sql, Object... params) {
        Map<LocalDate, Long> m = new LinkedHashMap<>();
        query(sql, rs -> {
            m.put(rs.getDate("d").toLocalDate(), rs.getLong("n"));
            return null;
        }, params);
        return m;
    }

    @Override
    public Map<LocalDate, Long> newCustomersByDay(Instant since) {
        return byDay("SELECT " + DAY.formatted("created_at") + " AS d, COUNT(*) AS n FROM users"
                + " WHERE role = 'CUSTOMER' AND email NOT LIKE '%.test' AND created_at >= ? GROUP BY d", since);
    }

    @Override
    public Map<LocalDate, Long> newShopsByDay(Instant since) {
        return byDay("SELECT " + DAY.formatted("sh.created_at") + " AS d, COUNT(*) AS n FROM shops sh"
                + " JOIN users u ON u.id = sh.seller_id"
                + " WHERE u.email NOT LIKE '%.test' AND sh.created_at >= ? GROUP BY d", since);
    }

    @Override
    public Map<LocalDate, Long> ordersByDay(Instant since) {
        return byDay("SELECT " + DAY.formatted("o.confirmed_at") + " AS d, COUNT(*) AS n FROM orders o"
                + " JOIN users c ON c.id = o.customer_id JOIN shops sh ON sh.id = o.shop_id JOIN users s ON s.id = sh.seller_id"
                + " WHERE o.confirmed_at >= ? AND c.email NOT LIKE '%.test' AND s.email NOT LIKE '%.test' GROUP BY d", since);
    }

    @Override
    public Map<LocalDate, Long> itemsRescuedByDay(Instant since) {
        return byDay("SELECT " + DAY.formatted("o.completed_at") + " AS d, SUM(oi.quantity) AS n FROM orders o"
                + " JOIN order_items oi ON oi.order_id = o.id"
                + " JOIN users c ON c.id = o.customer_id JOIN shops sh ON sh.id = o.shop_id JOIN users s ON s.id = sh.seller_id"
                + " WHERE o.status = 'COMPLETED' AND o.completed_at >= ? AND c.email NOT LIKE '%.test' AND s.email NOT LIKE '%.test'"
                + " GROUP BY d", since);
    }

    @Override
    public List<QuietShop> quietShops(Instant before) {
        return query("""
                        SELECT * FROM (
                            SELECT sh.id, sh.seller_id, sh.name, u.full_name, u.mobile, sh.created_at,
                                   (SELECT MAX(l.created_at) FROM listings l WHERE l.shop_id = sh.id) AS last_deal
                            FROM shops sh
                            JOIN users u ON u.id = sh.seller_id
                            JOIN sellers se ON se.user_id = u.id
                            WHERE se.status = 'VERIFIED' AND u.active = TRUE AND u.email NOT LIKE '%.test'
                        ) q
                        WHERE q.last_deal IS NULL OR q.last_deal < ?
                        ORDER BY q.last_deal IS NOT NULL, q.last_deal, q.created_at""",
                rs -> new QuietShop(rs.getLong("id"), rs.getLong("seller_id"), rs.getString("name"), rs.getString("full_name"), rs.getString("mobile"),
                        instant(rs, "created_at"), instant(rs, "last_deal")),
                before);
    }
}
