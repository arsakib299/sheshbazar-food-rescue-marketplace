package com.sheshbazar.model;

import com.sheshbazar.strategy.DiscountStrategy;
import com.sheshbazar.strategy.NoDiscount;

import java.time.Instant;

/** Inheritance: a listing for units of one product batch. Price = seller-approved discount, never below the floor. */
public class SingleItemListing extends Listing {
    private long productId;
    private Batch batch;
    private DiscountStrategy discount = NoDiscount.INSTANCE;

    @Override
    public ListingType getType() {
        return ListingType.SINGLE;
    }

    /** Overriding: strategy price clamped to the seller's minimum price. */
    @Override
    public Money getPayablePrice() {
        return discount.apply(getOriginalPrice()).max(getFloorPrice());
    }

    @Override
    public boolean isAvailableAt(Instant now) {
        return isOpenAt(now)
                && batch != null
                && batch.getStatus() == BatchStatus.ACTIVE
                && batch.getQuantity() > 0
                && !batch.isExpiredAt(now);
    }

    @Override
    public int getStock() {
        return batch == null ? 0 : batch.getQuantity();
    }

    /** Strategy pattern: the seller swaps the pricing behaviour at runtime. */
    public void applyDiscount(DiscountStrategy strategy) {
        this.discount = strategy == null ? NoDiscount.INSTANCE : strategy;
    }

    public boolean isFloorApplied() {
        return discount.apply(getOriginalPrice()).isLessThan(getFloorPrice());
    }

    public DiscountStrategy getDiscount() {
        return discount;
    }

    public long getProductId() {
        return productId;
    }

    public void setProductId(long productId) {
        this.productId = productId;
    }

    public Batch getBatch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }
}
