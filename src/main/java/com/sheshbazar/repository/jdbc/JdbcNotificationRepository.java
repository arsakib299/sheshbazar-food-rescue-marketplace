package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Notification;
import com.sheshbazar.model.NotificationFilter;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.NotificationRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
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
        return findRecent(userId, NotificationFilter.ALL, limit);
    }

    @Override
    public List<Notification> findRecent(long userId, NotificationFilter filter, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM notifications WHERE user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);
        if (filter == NotificationFilter.UNREAD) {
            sql.append(" AND is_read = FALSE");
        } else if (!filter.getMessageKeys().isEmpty()) {
            sql.append(" AND message_key IN (")
                    .append(String.join(", ", Collections.nCopies(filter.getMessageKeys().size(), "?"))).append(')');
            params.addAll(filter.getMessageKeys());
        }
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ?");
        params.add(limit);
        return query(sql.toString(), JdbcNotificationRepository::map, params.toArray());
    }

    private static Notification map(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setId(rs.getLong("id"));
        n.setUserId(rs.getLong("user_id"));
        n.setMessageKey(rs.getString("message_key"));
        n.setArgs(rs.getString("args"));
        n.setLink(rs.getString("link"));
        n.setRead(rs.getBoolean("is_read"));
        n.setCreatedAt(instant(rs, "created_at"));
        return n;
    }

    @Override
    public boolean markRead(long userId, long notificationId) {
        return update("UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ? AND is_read = FALSE",
                notificationId, userId) > 0;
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
