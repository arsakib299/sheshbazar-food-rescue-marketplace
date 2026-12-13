package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;

/** A problem a customer reported after collecting an order. */
public record OrderIssue(long id, long orderId, long shopId, long sellerId, long customerId, String shopName, String customerName,
                         Kind kind, String details, boolean hasPhoto, IssueStatus status, Offer offer, String reply,
                         String adminNote, Instant createdAt, Instant repliedAt, Instant closedAt) {

    /** The shop gets the first chance to put it right. */
    public static final Duration SHOP_ANSWERS_WITHIN = Duration.ofHours(24);
    /** An answered case closes as solved when the customer says nothing for this long. */
    public static final Duration CUSTOMER_ANSWERS_WITHIN = Duration.ofHours(72);

    public enum Kind {
        QUALITY, EXPIRED, MISSING, WRONG_ITEM, OTHER
    }

    /** What the shop offers to put it right (handled at the shop, as payment is in cash). */
    public enum Offer {
        REFUND, REPLACEMENT, EXPLANATION
    }

    public long getId() {
        return id;
    }

    public long getOrderId() {
        return orderId;
    }

    public long getShopId() {
        return shopId;
    }

    public String getShopName() {
        return shopName;
    }

    public String getCustomerName() {
        return customerName;
    }

    public Kind getKind() {
        return kind;
    }

    public String getDetails() {
        return details;
    }

    public boolean isPhoto() {
        return hasPhoto;
    }

    public IssueStatus getStatus() {
        return status;
    }

    public Offer getOffer() {
        return offer;
    }

    public String getReply() {
        return reply;
    }

    public String getAdminNote() {
        return adminNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRepliedAt() {
        return repliedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    /** When the shop must have answered (OPEN) or the case closes by itself (ANSWERED). */
    public Instant getDeadline() {
        return switch (status) {
            case OPEN -> createdAt.plus(SHOP_ANSWERS_WITHIN);
            case ANSWERED -> repliedAt.plus(CUSTOMER_ANSWERS_WITHIN);
            default -> null;
        };
    }
}
