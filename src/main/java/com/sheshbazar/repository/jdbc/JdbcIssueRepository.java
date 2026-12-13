package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.IssueStatus;
import com.sheshbazar.model.OrderIssue;
import com.sheshbazar.model.TrustScore;
import com.sheshbazar.repository.IssueRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcIssueRepository extends JdbcSupport implements IssueRepository {
    /** Everything except the picture itself. */
    private static final String SELECT = """
            SELECT i.id, i.order_id, i.shop_id, i.customer_id, i.kind, i.details, i.photo_type, i.status, i.offer, i.reply,
                   i.admin_note, i.created_at, i.replied_at, i.closed_at, s.name AS shop_name, s.seller_id, u.full_name
            FROM order_issues i JOIN shops s ON s.id = i.shop_id JOIN users u ON u.id = i.customer_id
            """;
    private static final String OPEN_FIRST = " ORDER BY i.status IN ('OPEN', 'ANSWERED', 'ESCALATED') DESC, i.created_at DESC LIMIT 100";

    public JdbcIssueRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public long insert(long orderId, long shopId, long customerId, OrderIssue.Kind kind, String details, Photo photo, Instant at) {
        return insert("INSERT INTO order_issues (order_id, shop_id, customer_id, kind, details, photo, photo_type, created_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)", orderId, shopId, customerId, kind, details,
                photo == null ? null : photo.data(), photo == null ? null : photo.contentType(), at);
    }

    @Override
    public Optional<OrderIssue> findById(long id) {
        return queryOne(SELECT + " WHERE i.id = ?", JdbcIssueRepository::map, id);
    }

    @Override
    public Optional<OrderIssue> findByOrder(long orderId) {
        return queryOne(SELECT + " WHERE i.order_id = ?", JdbcIssueRepository::map, orderId);
    }

    @Override
    public List<OrderIssue> findByShop(long shopId) {
        return query(SELECT + " WHERE i.shop_id = ?" + OPEN_FIRST, JdbcIssueRepository::map, shopId);
    }

    @Override
    public List<OrderIssue> findForAdmin() {
        return query(SELECT + " ORDER BY i.status = 'ESCALATED' DESC, i.created_at DESC LIMIT 100", JdbcIssueRepository::map);
    }

    @Override
    public long countByStatus(IssueStatus status) {
        return queryLong("SELECT COUNT(*) FROM order_issues WHERE status = ?", status);
    }

    @Override
    public long countOpenByShop(long shopId) {
        return queryLong("SELECT COUNT(*) FROM order_issues WHERE shop_id = ? AND status = 'OPEN'", shopId);
    }

    @Override
    public List<OrderIssue> findOverdue(Instant openBefore, Instant answeredBefore) {
        return query(SELECT + " WHERE (i.status = 'OPEN' AND i.created_at <= ?) OR (i.status = 'ANSWERED' AND i.replied_at <= ?)",
                JdbcIssueRepository::map, openBefore, answeredBefore);
    }

    @Override
    public Optional<Photo> photo(long id) {
        return queryOne("SELECT photo, photo_type FROM order_issues WHERE id = ? AND photo IS NOT NULL",
                rs -> new Photo(rs.getBytes("photo"), rs.getString("photo_type")), id);
    }

    @Override
    public boolean answer(long id, OrderIssue.Offer offer, String reply, Instant at) {
        return update("UPDATE order_issues SET status = 'ANSWERED', offer = ?, reply = ?, replied_at = ? WHERE id = ? AND status = 'OPEN'",
                offer, reply, at, id) == 1;
    }

    @Override
    public boolean move(long id, IssueStatus from, IssueStatus to, String adminNote, Instant at) {
        return update("UPDATE order_issues SET status = ?, admin_note = COALESCE(?, admin_note), closed_at = ? WHERE id = ? AND status = ?",
                to, adminNote, to.isOpen() ? null : at, id, from) == 1;
    }

    @Override
    public TrustScore trust(long shopId, Instant since) {
        return queryOne("""
                        SELECT (SELECT COUNT(*) FROM orders WHERE shop_id = ? AND status = 'COMPLETED' AND completed_at >= ?) AS done,
                               (SELECT COUNT(*) FROM shop_reviews WHERE shop_id = ? AND created_at >= ?) AS ratings,
                               (SELECT COALESCE(AVG(rating), 0) FROM shop_reviews WHERE shop_id = ? AND created_at >= ?) AS average,
                               (SELECT COUNT(DISTINCT customer_id) FROM order_issues
                                WHERE shop_id = ? AND status = 'UPHELD' AND created_at >= ?) AS upheld,
                               (SELECT COUNT(*) FROM order_issues
                                WHERE shop_id = ? AND status = 'RESOLVED' AND created_at >= ?) AS solved""",
                rs -> new TrustScore(rs.getInt("done"), rs.getInt("ratings"), rs.getDouble("average"), rs.getInt("upheld"), rs.getInt("solved")),
                shopId, since, shopId, since, shopId, since, shopId, since, shopId, since)
                .orElseGet(() -> new TrustScore(0, 0, 0, 0, 0));
    }

    private static OrderIssue map(ResultSet rs) throws SQLException {
        String full = rs.getString("full_name");
        return new OrderIssue(rs.getLong("id"), rs.getLong("order_id"), rs.getLong("shop_id"), rs.getLong("seller_id"),
                rs.getLong("customer_id"), rs.getString("shop_name"), full == null ? "" : full.trim().split("\\s+")[0],
                enumOf(OrderIssue.Kind.class, rs, "kind"), rs.getString("details"), rs.getString("photo_type") != null,
                enumOf(IssueStatus.class, rs, "status"), enumOf(OrderIssue.Offer.class, rs, "offer"), rs.getString("reply"),
                rs.getString("admin_note"), instant(rs, "created_at"), instant(rs, "replied_at"), instant(rs, "closed_at"));
    }
}
