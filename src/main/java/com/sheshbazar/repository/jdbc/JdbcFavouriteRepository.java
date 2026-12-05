package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.FavouriteRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.time.Instant;
import java.util.List;

public class JdbcFavouriteRepository extends JdbcSupport implements FavouriteRepository {

    public JdbcFavouriteRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public boolean isFavourite(long customerId, long shopId) {
        return queryLong("SELECT COUNT(*) FROM favourite_shops WHERE customer_id = ? AND shop_id = ?", customerId, shopId) > 0;
    }

    @Override
    public void add(long customerId, long shopId, Instant at) {
        update("INSERT IGNORE INTO favourite_shops (customer_id, shop_id, created_at) VALUES (?, ?, ?)", customerId, shopId, at);
    }

    @Override
    public void remove(long customerId, long shopId) {
        update("DELETE FROM favourite_shops WHERE customer_id = ? AND shop_id = ?", customerId, shopId);
    }

    @Override
    public List<Long> shopIds(long customerId) {
        return query("SELECT shop_id FROM favourite_shops WHERE customer_id = ? ORDER BY created_at DESC",
                rs -> rs.getLong(1), customerId);
    }

    @Override
    public List<Follower> followers(long shopId) {
        return query("""
                        SELECT f.customer_id, u.email, o.customer_id IS NULL AS emails_on, f.last_notified_at
                        FROM favourite_shops f
                        JOIN users u ON u.id = f.customer_id AND u.active = TRUE
                        LEFT JOIN deal_email_optouts o ON o.customer_id = f.customer_id
                        WHERE f.shop_id = ?""",
                rs -> new Follower(rs.getLong("customer_id"), rs.getString("email"), rs.getBoolean("emails_on"),
                        instant(rs, "last_notified_at")), shopId);
    }

    @Override
    public void markNotified(long customerId, long shopId, Instant at) {
        update("UPDATE favourite_shops SET last_notified_at = ? WHERE customer_id = ? AND shop_id = ?", at, customerId, shopId);
    }

    @Override
    public boolean emailsOn(long customerId) {
        return queryLong("SELECT COUNT(*) FROM deal_email_optouts WHERE customer_id = ?", customerId) == 0;
    }

    @Override
    public void setEmailsOn(long customerId, boolean on, Instant at) {
        if (on) {
            update("DELETE FROM deal_email_optouts WHERE customer_id = ?", customerId);
        } else {
            update("INSERT IGNORE INTO deal_email_optouts (customer_id, created_at) VALUES (?, ?)", customerId, at);
        }
    }
}
