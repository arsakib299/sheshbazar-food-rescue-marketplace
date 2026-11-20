package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Notification;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.NotificationRepository;

import java.util.List;

public class JdbcNotificationRepository extends JdbcSupport implements NotificationRepository {

    public JdbcNotificationRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(Notification n) {
        long id = insert("""
                        INSERT INTO notifications (user_id, message_key, args, link, is_read, created_at)
                        VALUES (?, ?, ?, ?, FALSE, ?)""",
                n.getUserId(), n.getMessageKey(), n.getArgs(), n.getLink(), n.getCreatedAt());
        n.setId(id);
        return id;
    }

    @Override
    public List<Notification> findRecent(long userId, int limit) {
        return query("SELECT * FROM notifications WHERE user_id = ? ORDER BY created_at DESC, id DESC LIMIT ?", rs -> {
            Notification n = new Notification();
            n.setId(rs.getLong("id"));
            n.setUserId(rs.getLong("user_id"));
            n.setMessageKey(rs.getString("message_key"));
            n.setArgs(rs.getString("args"));
            n.setLink(rs.getString("link"));
            n.setRead(rs.getBoolean("is_read"));
            n.setCreatedAt(instant(rs, "created_at"));
            return n;
        }, userId, limit);
    }

    @Override
    public long countUnread(long userId) {
        return queryLong("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE", userId);
    }

    @Override
    public void markAllRead(long userId) {
        update("UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE", userId);
    }
}
