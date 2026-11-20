package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;

/** One production/delivery lot of a product with its own quantity and expiry instant. */
public class Batch {
    private long id;
    private long productId;
    private String batchNumber;
    private int quantity;
    private int initialQuantity;
    private Instant expiryAt;
    private BatchStatus status = BatchStatus.ACTIVE;
    private Instant createdAt;
    /** View fields filled by joins. */
    private String productName;
    private FoodType foodType;
    private Long listingId;

    public Batch() {
    }

    public Batch(long productId, String batchNumber, int quantity, Instant expiryAt, Instant createdAt) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (batchNumber == null || batchNumber.isBlank()) {
            throw new IllegalArgumentException("Batch number required");
        }
        this.productId = productId;
        this.batchNumber = batchNumber.trim();
        this.quantity = quantity;
        this.initialQuantity = quantity;
        this.expiryAt = expiryAt;
        this.createdAt = createdAt;
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiryAt);
    }

    public Duration remainingAt(Instant now) {
        Duration d = Duration.between(now, expiryAt);
        return d.isNegative() ? Duration.ZERO : d;
    }

    /** Sellable = active, in stock, and not inside the stop-selling buffer before expiry. */
    public boolean isSellableAt(Instant now, Duration stopSellingBuffer) {
        return status == BatchStatus.ACTIVE && quantity > 0 && now.isBefore(expiryAt.minus(stopSellingBuffer));
    }

    public ExpiryState expiryStateAt(Instant now, Duration stopSellingBuffer) {
        return ExpiryState.of(Duration.between(now, expiryAt), stopSellingBuffer);
    }

    public boolean isSoldOut() {
        return quantity == 0;
    }

    /** State pattern: transition is validated by the current state. */
    public void changeStatus(BatchStatus next) {
        this.status = status.transitionTo(next);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getInitialQuantity() {
        return initialQuantity;
    }

    public void setInitialQuantity(int initialQuantity) {
        this.initialQuantity = initialQuantity;
    }

    public Instant getExpiryAt() {
        return expiryAt;
    }

    public void setExpiryAt(Instant expiryAt) {
        this.expiryAt = expiryAt;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public void setStatus(BatchStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public FoodType getFoodType() {
        return foodType;
    }

    public void setFoodType(FoodType foodType) {
        this.foodType = foodType;
    }

    public Long getListingId() {
        return listingId;
    }

    public void setListingId(Long listingId) {
        this.listingId = listingId;
    }
}
