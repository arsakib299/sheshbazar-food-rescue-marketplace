package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.AuditEntry;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

public class JdbcAuditLogRepository extends JdbcSupport implements AuditLogRepository {
    private static final String SELECT =
            "SELECT a.*, u.full_name FROM audit_log a JOIN users u ON u.id = a.actor_id";

    public JdbcAuditLogRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public void insert(long actorId, String action, String targetType, long targetId, String reason, Instant at) {
        update("INSERT INTO audit_log (actor_id, action, target_type, target_id, reason, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                actorId, action, targetType, targetId, reason, at);
    }

    @Override
    public List<AuditEntry> findRecent(int limit) {
        return query(SELECT + " ORDER BY a.created_at DESC, a.id DESC LIMIT ?", JdbcAuditLogRepository::map, limit);
    }

    @Override
    public List<AuditEntry> findByTarget(String targetType, long targetId) {
        return query(SELECT + " WHERE a.target_type = ? AND a.target_id = ? ORDER BY a.created_at DESC, a.id DESC",
                JdbcAuditLogRepository::map, targetType, targetId);
    }

    private static AuditEntry map(ResultSet rs) throws SQLException {
        return new AuditEntry(rs.getLong("id"), rs.getLong("actor_id"), rs.getString("full_name"),
                rs.getString("action"), rs.getString("target_type"), rs.getLong("target_id"),
                rs.getString("reason"), instant(rs, "created_at"));
    }
}
