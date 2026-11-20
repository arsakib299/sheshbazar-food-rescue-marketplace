package com.sheshbazar.repository;

import java.time.Instant;

public interface AlertLogRepository {

    /**
     * Records that an alert for (batch, threshold) was raised.
     * Returns false if it already existed (enforced by the unique key, so it is safe under concurrency).
     */
    boolean insertIfAbsent(long batchId, int thresholdHours, Instant at);
}
