package com.sheshbazar.repository;

import com.sheshbazar.model.IssueStatus;
import com.sheshbazar.model.OrderIssue;
import com.sheshbazar.model.TrustScore;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Problems reported after pickup, and the numbers behind a shop's trust score. */
public interface IssueRepository {

    record Photo(byte[] data, String contentType) {
    }

    long insert(long orderId, long shopId, long customerId, OrderIssue.Kind kind, String details, Photo photoOrNull, Instant at);

    Optional<OrderIssue> findById(long id);

    Optional<OrderIssue> findByOrder(long orderId);

    /** Open cases first, then the newest. */
    List<OrderIssue> findByShop(long shopId);

    List<OrderIssue> findForAdmin();

    long countByStatus(IssueStatus status);

    long countOpenByShop(long shopId);

    /** Unanswered by the shop since {@code openBefore}, or answered and left alone by the customer since {@code answeredBefore}. */
    List<OrderIssue> findOverdue(Instant openBefore, Instant answeredBefore);

    Optional<Photo> photo(long id);

    /** Atomic: only while the case is still {@code from}. */
    boolean answer(long id, OrderIssue.Offer offer, String reply, Instant at);

    boolean move(long id, IssueStatus from, IssueStatus to, String adminNote, Instant at);

    TrustScore trust(long shopId, Instant since);
}
