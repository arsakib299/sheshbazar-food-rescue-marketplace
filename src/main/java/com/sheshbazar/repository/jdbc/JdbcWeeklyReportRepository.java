package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.WeeklyReportRepository;

import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class JdbcWeeklyReportRepository extends JdbcSupport implements WeeklyReportRepository {

    public JdbcWeeklyReportRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public List<Recipient> recipients() {
        return query("""
                        SELECT sh.id AS shop_id, sh.name AS shop_name, u.id AS seller_id, u.full_name, u.email
                        FROM shops sh
                        JOIN sellers se ON se.user_id = sh.seller_id
                        JOIN users u ON u.id = sh.seller_id
                        WHERE se.status = 'VERIFIED' AND u.active = TRUE AND sh.weekly_report_email = TRUE
                        ORDER BY sh.id""",
                rs -> new Recipient(rs.getLong("shop_id"), rs.getString("shop_name"), rs.getLong("seller_id"),
                        rs.getString("full_name"), rs.getString("email")));
    }

    @Override
    public Week week(long shopId, Instant from, Instant to) {
        return queryOne("""
                        SELECT COUNT(*) AS orders,
                               COALESCE(SUM(o.total), 0) AS gross,
                               COALESCE(SUM(o.original_total - o.total), 0) AS savings,
                               COALESCE(SUM(o.commission), 0) AS commission,
                               COALESCE((SELECT SUM(oi.quantity) FROM order_items oi JOIN orders o2 ON o2.id = oi.order_id
                                         WHERE o2.shop_id = ? AND o2.status = 'COMPLETED'
                                           AND o2.completed_at >= ? AND o2.completed_at < ?), 0) AS items,
                               (SELECT COUNT(*) FROM orders o3 WHERE o3.shop_id = ? AND o3.status = 'NO_SHOW'
                                  AND o3.pickup_end >= ? AND o3.pickup_end < ?) AS no_shows
                        FROM orders o
                        WHERE o.shop_id = ? AND o.status = 'COMPLETED' AND o.completed_at >= ? AND o.completed_at < ?""",
                rs -> new Week(rs.getLong("orders"), rs.getLong("items"), money(rs, "gross"), money(rs, "savings"),
                        money(rs, "commission"), rs.getLong("no_shows")),
                shopId, from, to, shopId, from, to, shopId, from, to).orElseThrow();
    }

    @Override
    public long liveDeals(long shopId, Instant now) {
        return queryLong("SELECT COUNT(*) FROM listings WHERE shop_id = ? AND status = 'ACTIVE' AND sell_until > ?",
                shopId, now);
    }

    @Override
    public boolean claim(long shopId, LocalDate weekStart, Instant at) {
        return update("INSERT IGNORE INTO seller_weekly_reports (shop_id, week_start, sent_at) VALUES (?, ?, ?)",
                shopId, Date.valueOf(weekStart), at) == 1;
    }

    @Override
    public boolean isEnabled(long shopId) {
        return queryLong("SELECT COUNT(*) FROM shops WHERE id = ? AND weekly_report_email = TRUE", shopId) > 0;
    }

    @Override
    public void setEnabled(long shopId, boolean on) {
        update("UPDATE shops SET weekly_report_email = ? WHERE id = ?", on, shopId);
    }
}
