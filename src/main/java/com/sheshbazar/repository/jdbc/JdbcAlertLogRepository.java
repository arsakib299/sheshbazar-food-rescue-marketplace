package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.repository.AlertLogRepository;
import com.sheshbazar.repository.JdbcSupport;

import java.time.Instant;

public class JdbcAlertLogRepository extends JdbcSupport implements AlertLogRepository {

    public JdbcAlertLogRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public boolean insertIfAbsent(long batchId, int thresholdHours, Instant at) {
        // INSERT IGNORE + UNIQUE(batch_id, threshold_hours): affected rows is 1 only for the first alert.
        return update("INSERT IGNORE INTO alert_log (batch_id, threshold_hours, created_at) VALUES (?, ?, ?)",
                batchId, thresholdHours, at) == 1;
    }
}
