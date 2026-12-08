package com.sheshbazar.repository;

import com.sheshbazar.model.ChangeRequest;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Seller edits waiting for (or decided by) an admin. */
public interface ChangeRequestRepository {

    long insert(ChangeRequest request);

    Optional<ChangeRequest> findById(long id);

    /** The open request of a shop (productId null) or of one product. */
    Optional<ChangeRequest> findPending(ChangeRequest.Kind kind, long shopId, Long productId);

    /** Replaces the values and note of an open request (the seller edited again before the admin decided). */
    void replacePending(long id, String oldValues, String newValues, String note, Instant at);

    List<ChangeRequest> findPendingAll();

    List<ChangeRequest> findDecided(int limit);

    long countPending();

    /** Moves an open request to its final status; false when it was no longer open. */
    boolean decide(long id, ChangeRequest.Status status, Long adminId, String adminNote, Instant at);
}
