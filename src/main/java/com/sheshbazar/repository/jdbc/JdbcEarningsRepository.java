package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.repository.EarningsRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class JdbcEarningsRepository extends JdbcSupport implements EarningsRepository {
    /** Sum columns shared by the per-shop and platform-wide queries. */
    private static final String SUMS = """
            COUNT(*) AS n,
            COALESCE(SUM(o.total), 0) AS gross,
            COALESCE(SUM(COALESCE(o.commission, 0)), 0) AS comm
            """;

    public JdbcEarningsRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public List<Line> lines(long shopId, Instant from, Instant to) {
        return query("""
                        SELECT o.id, o.completed_at, o.payment_method, o.total, o.commission_rate, o.commission
                        FROM orders o
                        WHERE o.shop_id = ? AND o.status = 'COMPLETED' AND o.completed_at >= ? AND o.completed_at < ?
                        ORDER BY o.completed_at DESC""",
                rs -> new Line(rs.getLong("id"), instant(rs, "completed_at"),
                        enumOf(PaymentType.class, rs, "payment_method"), money(rs, "total"),
                        rs.getBigDecimal("commission_rate"), money(rs, "commission")),
                shopId, from, to);
    }

    @Override
    public List<Day> daily(long shopId, Instant from) {
        // Bangladesh has no daylight saving time, so a fixed +06:00 gives the local date on MySQL and TiDB alike.
        return query("""
                        SELECT DATE(CONVERT_TZ(o.completed_at, '+00:00', '+06:00')) AS d, COUNT(*) AS n, SUM(o.total) AS gross
                        FROM orders o
                        WHERE o.shop_id = ? AND o.status = 'COMPLETED' AND o.completed_at >= ?
                        GROUP BY d ORDER BY d""",
                rs -> new Day(rs.getDate("d").toLocalDate(), rs.getLong("n"), money(rs, "gross")), shopId, from);
    }

    @Override
    public List<Sums> byShop(Instant from, Instant to) {
        return query("SELECT s.id AS shop_id, s.name AS shop_name, " + SUMS + """
                        FROM orders o JOIN shops s ON s.id = o.shop_id
                        WHERE o.status = 'COMPLETED' AND o.completed_at >= ? AND o.completed_at < ?
                        GROUP BY s.id, s.name
                        ORDER BY comm DESC, gross DESC""",
                rs -> sums(rs, rs.getLong("shop_id"), rs.getString("shop_name")), from, to);
    }

    @Override
    public Sums total(Instant from, Instant to) {
        List<Object> params = new ArrayList<>();
        String where = "o.status = 'COMPLETED'";
        if (from != null) {
            where += " AND o.completed_at >= ?";
            params.add(from);
        }
        if (to != null) {
            where += " AND o.completed_at < ?";
            params.add(to);
        }
        return queryOne("SELECT " + SUMS + " FROM orders o WHERE " + where, rs -> sums(rs, 0, null), params.toArray())
                .orElseThrow();
    }

    private static Sums sums(ResultSet rs, long shopId, String shopName) throws SQLException {
        return new Sums(shopId, shopName, rs.getLong("n"), money(rs, "gross"), money(rs, "comm"));
    }
}
