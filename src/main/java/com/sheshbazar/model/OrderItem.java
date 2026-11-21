package com.sheshbazar.model;

/** One line of an order. {@code unitPrice} is frozen at purchase time and never recomputed. */
public class OrderItem {
    private long id;
    private long orderId;
    private long listingId;
    private Long batchId;
    private String title;
    private int quantity;
    private Money unitPrice;
    private Money originalUnitPrice;
    /** Photo of the product behind the listing, for display only; version 0 means no photo. */
    private long imageProductId;
    private long imageVersion;

    public OrderItem() {
    }

    public OrderItem(long listingId, Long batchId, String title, int quantity, Money unitPrice, Money originalUnitPrice) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (originalUnitPrice.isLessThan(unitPrice)) {
            throw new IllegalArgumentException("Paid price cannot exceed the original price");
        }
        this.listingId = listingId;
        this.batchId = batchId;
        this.title = title;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.originalUnitPrice = originalUnitPrice;
    }

    public Money getLineTotal() {
        return unitPrice.times(quantity);
    }

    /** Discount of the frozen unit price, rounded the same way as {@link Listing#getDiscountPercent()}. */
    public int getDiscountPercent() {
        return unitPrice.percentBelow(originalUnitPrice);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getOrderId() {
        return orderId;
    }

    public void setOrderId(long orderId) {
        this.orderId = orderId;
    }

    public long getListingId() {
        return listingId;
    }

    public void setListingId(long listingId) {
        this.listingId = listingId;
    }

    public Long getBatchId() {
        return batchId;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Money getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(Money unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Money getOriginalUnitPrice() {
        return originalUnitPrice;
    }

    public void setOriginalUnitPrice(Money originalUnitPrice) {
        this.originalUnitPrice = originalUnitPrice;
    }

    public long getImageProductId() {
        return imageProductId;
    }

    public long getImageVersion() {
        return imageVersion;
    }

    public boolean isHasImage() {
        return imageVersion > 0 && imageProductId > 0;
    }

    public void setImage(long productId, long version) {
        this.imageProductId = productId;
        this.imageVersion = version;
    }
}
