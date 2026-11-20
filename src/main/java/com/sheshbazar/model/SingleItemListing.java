package com.sheshbazar.model;

import com.sheshbazar.strategy.DiscountStrategy;
import com.sheshbazar.strategy.NoDiscount;

import java.time.Instant;

/** Inheritance: a listing for units of one product batch. Price = seller-approved discount, never below the floor. */
public class SingleItemListing extends Listing {
    private long productId;
    private Batch batch;
    private DiscountStrategy discount = NoDiscount.INSTANCE;

    public SingleItemListing() {
    }

    /**
     * Copy constructor: relist from a saved template. Copies what describes the product and its prices;
     * identity, batch, windows and status are new. The discount is not copied, so a fresh seller decision is needed.
     */
    public SingleItemListing(SingleItemListing template) {
        setShopId(template.getShopId());
        setShop(template.getShop());
        setProductId(template.getProductId());
        setTitle(template.getTitle());
        setDescription(template.getDescription());
        setCategory(template.getCategory());
        setFoodType(template.getFoodType());
        setOriginalPrice(template.getOriginalPrice());
        setFloorPrice(template.getFloorPrice());
    }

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
