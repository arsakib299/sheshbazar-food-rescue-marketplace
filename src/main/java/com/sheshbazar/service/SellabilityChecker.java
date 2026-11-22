package com.sheshbazar.service;

import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ExpiredBatchException;
import com.sheshbazar.exception.InsufficientStockException;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.policy.FoodSafetyPolicyFactory;

import java.time.Duration;
import java.time.Instant;

/**
 * The single place that decides whether a listing may be sold right now: listing availability,
 * the platform stop-selling buffer and the food-safety policy. Used when adding to cart, at checkout
 * and again when the reservation is paid.
 */
public class SellabilityChecker {
    private final SettingsService settings;

    public SellabilityChecker(SettingsService settings) {
        this.settings = settings;
    }

    public boolean isSellable(Listing listing, Instant now) {
        try {
            requireSellable(listing, now, 1);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    public void requireSellable(Listing listing, Instant now, int quantity) {
        if (listing.getShop() != null && !listing.getShop().isVerified()) {
            throw new BusinessException("error.shopUnavailable");
        }
        // Full instants (stored in UTC) are compared, so overnight windows that end the next day stay open until then.
        if (listing.getPickupWindow().hasEnded(now)) {
            throw new BusinessException("error.pickupEnded", listing.getTitle());
        }
        if (listing instanceof SingleItemListing single) {
            requireBatchSafe(single, now);
        }
        if (!listing.isAvailableAt(now)) {
            if (listing.isSoldOut()) {
                throw new InsufficientStockException(listing.getTitle());
            }
            throw new ExpiredBatchException(listing.getTitle());
        }
        if (quantity > listing.getStock()) {
            throw new InsufficientStockException(listing.getTitle());
        }
    }

    /** Re-checks the batch against the stop-selling buffer and its food-safety policy (expired food is never sold). */
    public void requireBatchSafe(SingleItemListing single, Instant now) {
        Duration buffer = settings.stopSellingBuffer();
        Instant expiry = single.getBatch().getExpiryAt();
        boolean safe = now.plus(buffer).isBefore(expiry)
                && FoodSafetyPolicyFactory.forType(single.getFoodType())
                .isSafeToSell(single.getExpiryWindow().getListedAt(), expiry, buffer, now);
        if (!safe) {
            throw new ExpiredBatchException(single.getTitle());
        }
    }
}
