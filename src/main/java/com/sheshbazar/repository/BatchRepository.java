package com.sheshbazar.repository;

import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;

import java.time.Instant;
import java.util.List;

public interface BatchRepository extends Repository<Batch> {

    long insert(Batch batch);

    boolean existsNumber(long productId, String batchNumber);

    /** All non-removed batches of a shop, soonest expiry first. */
    List<Batch> findByShop(long shopId);

    /** Active or paused batches expiring at or before {@code horizon}, with their seller's alert settings. */
    List<ScanCandidate> findScanCandidates(Instant horizon);

    void updateStatus(long batchId, BatchStatus status);

    /**
     * Atomic stock decrement: succeeds only if enough stock remains.
     * Implemented as UPDATE ... SET quantity = quantity - ? WHERE id = ? AND quantity >= ?.
     */
    boolean decrementStock(long batchId, int quantity);

    void restoreStock(long batchId, int quantity);

    /** A batch plus the data the expiry scanner needs to raise alerts. */
    record ScanCandidate(Batch batch, long sellerId, String thresholdsCsv) {
    }
}
