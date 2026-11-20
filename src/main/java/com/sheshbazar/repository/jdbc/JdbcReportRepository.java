package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Report;
import com.sheshbazar.model.ReportReason;
import com.sheshbazar.model.ReportStatus;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.ReportRepository;

import java.util.List;

public class JdbcReportRepository extends JdbcSupport implements ReportRepository {

    public JdbcReportRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public boolean insertIfAbsent(Report r) {
        return update("""
                        INSERT IGNORE INTO reports (listing_id, customer_id, reason, details, status, created_at)
                        VALUES (?, ?, ?, ?, 'OPEN', ?)""",
                r.getListingId(), r.getCustomerId(), r.getReason(), r.getDetails(), r.getCreatedAt()) == 1;
    }

    @Override
    public List<Report> findOpenByListing(long listingId) {
        return query("""
                SELECT r.*, u.full_name FROM reports r JOIN users u ON u.id = r.customer_id
                WHERE r.listing_id = ? AND r.status = 'OPEN' ORDER BY r.created_at""", rs -> {
            Report r = new Report();
            r.setId(rs.getLong("id"));
            r.setListingId(rs.getLong("listing_id"));
            r.setCustomerId(rs.getLong("customer_id"));
            r.setReason(enumOf(ReportReason.class, rs, "reason"));
            r.setDetails(rs.getString("details"));
            r.setStatus(enumOf(ReportStatus.class, rs, "status"));
            r.setCreatedAt(instant(rs, "created_at"));
            r.setCustomerName(rs.getString("full_name"));
            return r;
        }, listingId);
    }

    @Override
    public void closeAllForListing(long listingId, ReportStatus status) {
        update("UPDATE reports SET status = ? WHERE listing_id = ? AND status = 'OPEN'", status, listingId);
    }
}
