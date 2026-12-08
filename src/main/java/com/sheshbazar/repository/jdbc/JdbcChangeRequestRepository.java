package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.ChangeRequest;
import com.sheshbazar.repository.ChangeRequestRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcChangeRequestRepository extends JdbcSupport implements ChangeRequestRepository {
    private static final String SELECT = """
            SELECT cr.*, sh.name AS shop_name, p.name AS product_name
            FROM change_requests cr
            JOIN shops sh ON sh.id = cr.shop_id
            LEFT JOIN products p ON p.id = cr.product_id
            """;

    public JdbcChangeRequestRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(ChangeRequest r) {
        long id = insert("""
                        INSERT INTO change_requests (kind, shop_id, product_id, seller_id, old_values, new_values, note,
                                                     status, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING', ?)""",
                r.getKind(), r.getShopId(), r.getProductId(), r.getSellerId(), ChangeRequest.encode(r.getOldValues()),
                ChangeRequest.encode(r.getNewValues()), r.getNote(), r.getCreatedAt());
        r.setId(id);
        return id;
    }

    @Override
    public Optional<ChangeRequest> findById(long id) {
        return queryOne(SELECT + " WHERE cr.id = ?", JdbcChangeRequestRepository::map, id);
    }

    @Override
    public Optional<ChangeRequest> findPending(ChangeRequest.Kind kind, long shopId, Long productId) {
        if (productId == null) {
            return queryOne(SELECT + " WHERE cr.status = 'PENDING' AND cr.kind = ? AND cr.shop_id = ? AND cr.product_id IS NULL"
                    + " ORDER BY cr.id DESC LIMIT 1", JdbcChangeRequestRepository::map, kind, shopId);
        }
        return queryOne(SELECT + " WHERE cr.status = 'PENDING' AND cr.kind = ? AND cr.shop_id = ? AND cr.product_id = ?"
                + " ORDER BY cr.id DESC LIMIT 1", JdbcChangeRequestRepository::map, kind, shopId, productId);
    }

    @Override
    public void replacePending(long id, String oldValues, String newValues, String note, Instant at) {
        update("UPDATE change_requests SET old_values = ?, new_values = ?, note = ?, created_at = ? WHERE id = ? AND status = 'PENDING'",
                oldValues, newValues, note, at, id);
    }

    @Override
    public List<ChangeRequest> findPendingAll() {
        return query(SELECT + " WHERE cr.status = 'PENDING' ORDER BY cr.created_at", JdbcChangeRequestRepository::map);
    }

    @Override
    public List<ChangeRequest> findDecided(int limit) {
        return query(SELECT + " WHERE cr.status <> 'PENDING' ORDER BY COALESCE(cr.decided_at, cr.created_at) DESC LIMIT ?",
                JdbcChangeRequestRepository::map, limit);
    }

    @Override
    public long countPending() {
        return queryLong("SELECT COUNT(*) FROM change_requests WHERE status = 'PENDING'");
    }

    @Override
    public boolean decide(long id, ChangeRequest.Status status, Long adminId, String adminNote, Instant at) {
        return update("""
                        UPDATE change_requests SET status = ?, decided_by = ?, admin_note = ?, decided_at = ?
                        WHERE id = ? AND status = 'PENDING'""",
                status, adminId, adminNote, at, id) == 1;
    }

    private static ChangeRequest map(ResultSet rs) throws SQLException {
        ChangeRequest r = new ChangeRequest();
        r.setId(rs.getLong("id"));
        r.setKind(enumOf(ChangeRequest.Kind.class, rs, "kind"));
        r.setShopId(rs.getLong("shop_id"));
        r.setProductId(nullableLong(rs, "product_id"));
        r.setSellerId(rs.getLong("seller_id"));
        r.setOldValues(ChangeRequest.decode(rs.getString("old_values")));
        r.setNewValues(ChangeRequest.decode(rs.getString("new_values")));
        r.setNote(rs.getString("note"));
        r.setStatus(enumOf(ChangeRequest.Status.class, rs, "status"));
        r.setAdminNote(rs.getString("admin_note"));
        r.setCreatedAt(instant(rs, "created_at"));
        r.setDecidedAt(instant(rs, "decided_at"));
        r.setDecidedBy(nullableLong(rs, "decided_by"));
        r.setShopName(rs.getString("shop_name"));
        r.setProductName(rs.getString("product_name"));
        return r;
    }
}
