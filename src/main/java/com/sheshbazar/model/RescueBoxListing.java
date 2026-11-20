package com.sheshbazar.model;

import java.time.Instant;

/**
 * Inheritance: a fixed-price mystery bundle. {@code originalPrice} holds the declared minimum value
 * and {@code floorPrice} the fixed box price, so savings are computed the same way as single items.
 */
public class RescueBoxListing extends Listing {
    private int boxTotal;
    private int boxRemaining;

    @Override
    public ListingType getType() {
        return ListingType.RESCUE_BOX;
    }

    /** Overriding: a box always costs its fixed price. */
    @Override
    public Money getPayablePrice() {
        return getFloorPrice();
    }

    @Override
    public boolean isAvailableAt(Instant now) {
        return isOpenAt(now) && boxRemaining > 0;
    }

    @Override
    public int getStock() {
        return boxRemaining;
    }

    public Money getDeclaredMinimumValue() {
        return getOriginalPrice();
    }

    public int getBoxTotal() {
        return boxTotal;
    }

    public void setBoxTotal(int boxTotal) {
        this.boxTotal = boxTotal;
    }

    public int getBoxRemaining() {
        return boxRemaining;
    }

    public void setBoxRemaining(int boxRemaining) {
        this.boxRemaining = boxRemaining;
    }
}
