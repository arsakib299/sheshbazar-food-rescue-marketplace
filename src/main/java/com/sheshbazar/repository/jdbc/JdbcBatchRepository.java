package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcBatchRepository extends JdbcSupport implements BatchRepository {
    private static final String SELECT = """
            SELECT b.*, p.name AS product_name, p.food_type, l.id AS listing_id
            FROM batches b
            JOIN products p ON p.id = b.product_id
            LEFT JOIN listings l ON l.batch_id = b.id
            """;

    public JdbcBatchRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Batch> findById(long id) {
        return queryOne(SELECT + " WHERE b.id = ?", JdbcBatchRepository::map, id);
    }

    @Override
    public long insert(Batch b) {
        long id = insert("""
                        INSERT INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?)""",
                b.getProductId(), b.getBatchNumber(), b.getQuantity(), b.getInitialQuantity(), b.getExpiryAt(),
                b.getStatus(), b.getCreatedAt());
        b.setId(id);
        return id;
    }

    @Override
    public boolean existsNumber(long productId, String batchNumber) {
        return queryLong("SELECT COUNT(*) FROM batches WHERE product_id = ? AND batch_number = ?",
                productId, batchNumber) > 0;
    }

    @Override
    public List<Batch> findByShop(long shopId) {
        return query(SELECT + " WHERE p.shop_id = ? AND b.status <> 'REMOVED' ORDER BY b.expiry_at",
                JdbcBatchRepository::map, shopId);
    }

    @Override
    public List<ScanCandidate> findScanCandidates(Instant horizon) {
        return query("""
                        SELECT b.*, p.name AS product_name, p.food_type, l.id AS listing_id,
                               sh.seller_id, se.alert_thresholds
                        FROM batches b
                        JOIN products p ON p.id = b.product_id
                        JOIN shops sh ON sh.id = p.shop_id
                        JOIN sellers se ON se.user_id = sh.seller_id
                        LEFT JOIN listings l ON l.batch_id = b.id
                        WHERE b.status IN ('ACTIVE', 'PAUSED') AND b.expiry_at <= ?""",
                rs -> new ScanCandidate(map(rs), rs.getLong("seller_id"), rs.getString("alert_thresholds")),
                horizon);
    }

    @Override
    public void updateStatus(long batchId, BatchStatus status) {
        update("UPDATE batches SET status = ? WHERE id = ?", status, batchId);
    }

    @Override
    public boolean decrementStock(long batchId, int quantity) {
        // Atomic check-and-decrement: the row count tells us whether we won the race.
        return update("UPDATE batches SET quantity = quantity - ? WHERE id = ? AND quantity >= ? AND status = 'ACTIVE'",
                quantity, batchId, quantity) == 1;
    }

    @Override
    public void restoreStock(long batchId, int quantity) {
        update("UPDATE batches SET quantity = LEAST(initial_quantity, quantity + ?) WHERE id = ?", quantity, batchId);
    }

    private static Batch map(ResultSet rs) throws SQLException {
        Batch b = new Batch();
        b.setId(rs.getLong("id"));
        b.setProductId(rs.getLong("product_id"));
        b.setBatchNumber(rs.getString("batch_number"));
        b.setQuantity(rs.getInt("quantity"));
        b.setInitialQuantity(rs.getInt("initial_quantity"));
        b.setExpiryAt(instant(rs, "expiry_at"));
        b.setStatus(enumOf(BatchStatus.class, rs, "status"));
        b.setCreatedAt(instant(rs, "created_at"));
        b.setProductName(rs.getString("product_name"));
        b.setFoodType(enumOf(FoodType.class, rs, "food_type"));
        b.setListingId(nullableLong(rs, "listing_id"));
        return b;
    }
}
