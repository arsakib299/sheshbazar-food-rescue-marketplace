package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.AppConfig;
import com.sheshbazar.config.TransactionManager;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Exercises the real SQL against MySQL: concurrent buyers for the last unit, and the unique alert key.
 * Skipped automatically when no database is configured or reachable (e.g. in a clean CI build).
 */
class JdbcStockDecrementTest {
    private static HikariDataSource ds;
    private static long productId;
    private static long batchId;

    @BeforeAll
    static void connect() {
        AppConfig config = new AppConfig();
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.dbUrl());
        hc.setUsername(config.dbUser());
        hc.setPassword(config.dbPassword());
        hc.setMaximumPoolSize(4);
        hc.setInitializationFailTimeout(1);
        hc.setConnectionTimeout(2000);
        try {
            ds = new HikariDataSource(hc);
            try (Connection c = ds.getConnection(); Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT MIN(id) FROM shops")) {
                assumeTrue(rs.next() && rs.getLong(1) > 0, "no seeded shop");
                long shopId = rs.getLong(1);
                productId = insert(c, "INSERT INTO products (shop_id, name, category, food_type, unit, original_price, floor_price, created_at)"
                        + " VALUES (" + shopId + ", 'JUnit stock probe', 'SNACKS', 'PACKAGED', '1', 10, 5, UTC_TIMESTAMP())");
                batchId = insert(c, "INSERT INTO batches (product_id, batch_number, quantity, initial_quantity, expiry_at, status, created_at)"
                        + " VALUES (" + productId + ", 'JUNIT-1', 1, 1, UTC_TIMESTAMP() + INTERVAL 1 DAY, 'ACTIVE', UTC_TIMESTAMP())");
            }
        } catch (Exception e) {
            assumeTrue(false, "database not available: " + e.getMessage());
        }
    }

    private static long insert(Connection c, String sql) throws Exception {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    @AfterAll
    static void cleanUp() throws Exception {
        if (ds == null) {
            return;
        }
        if (productId > 0) {
            try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
                st.executeUpdate("DELETE FROM products WHERE id = " + productId); // cascades to batches and alert_log
            }
        }
        ds.close();
    }

    @Test
    void atomicDecrementLetsExactlyOneOfTwoBuyersTakeTheLastUnit() throws Exception {
        JdbcBatchRepository repo = new JdbcBatchRepository(new TransactionManager(ds));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return repo.decrementStock(batchId, 1);
            }));
        }
        start.countDown();
        int wins = 0;
        for (Future<Boolean> f : results) {
            if (f.get()) {
                wins++;
            }
        }
        pool.shutdown();
        assertEquals(1, wins);
        assertEquals(0, repo.findById(batchId).orElseThrow().getQuantity());
        assertFalse(repo.decrementStock(batchId, 1), "no stock left");
        repo.restoreStock(batchId, 5);
        assertEquals(1, repo.findById(batchId).orElseThrow().getQuantity(), "restore is capped at the initial quantity");
    }

    @Test
    void alertLogUniqueKeyAllowsOneRowPerBatchAndThreshold() {
        JdbcAlertLogRepository alerts = new JdbcAlertLogRepository(new TransactionManager(ds));
        Instant now = Instant.now();
        assertTrue(alerts.insertIfAbsent(batchId, 6, now));
        assertFalse(alerts.insertIfAbsent(batchId, 6, now));
        assertTrue(alerts.insertIfAbsent(batchId, 12, now));
    }
}
