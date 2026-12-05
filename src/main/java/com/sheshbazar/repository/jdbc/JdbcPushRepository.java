package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.PushRepository;

import java.time.Instant;
import java.util.List;

public class JdbcPushRepository extends JdbcSupport implements PushRepository {

    public JdbcPushRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public void save(long userId, String endpoint, String p256dh, String auth, String lang, Instant at) {
        update("""
                        INSERT INTO push_subscriptions (user_id, endpoint, p256dh, auth, lang, created_at)
                        VALUES (?, ?, ?, ?, ?, ?)
                        ON DUPLICATE KEY UPDATE user_id = VALUES(user_id), p256dh = VALUES(p256dh),
                                                auth = VALUES(auth), lang = VALUES(lang)""",
                userId, endpoint, p256dh, auth, lang, at);
    }

    @Override
    public void delete(long userId, String endpoint) {
        update("DELETE FROM push_subscriptions WHERE user_id = ? AND endpoint = ?", userId, endpoint);
    }

    @Override
    public void deleteEndpoint(String endpoint) {
        update("DELETE FROM push_subscriptions WHERE endpoint = ?", endpoint);
    }

    @Override
    public List<Subscription> forUser(long userId) {
        return query("SELECT id, user_id, endpoint, p256dh, auth, lang FROM push_subscriptions WHERE user_id = ?",
                rs -> new Subscription(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6)), userId);
    }

    @Override
    public long countForUser(long userId) {
        return queryLong("SELECT COUNT(*) FROM push_subscriptions WHERE user_id = ?", userId);
    }
}
