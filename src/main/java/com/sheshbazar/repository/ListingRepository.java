package com.sheshbazar.repository;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.SingleItemListing;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface ListingRepository extends Repository<Listing> {

    long insert(Listing listing);

    List<Listing> findByShop(long shopId);

    /** Candidate listings that pass the SQL-level availability filter. */
    List<Listing> search(ListingQuery query);

    /** Paused or reported listings for the admin moderation queue. */
    List<Listing> findModerationQueue();

    List<Listing> findAllForAdmin(ListingStatus statusOrNull);

    /** Active/paused single-item listings, used to recompute sell-until after a buffer change. */
    List<SingleItemListing> findOpenSingleItems();

    void updateStatus(long listingId, ListingStatus status);

    void updateDiscount(long listingId, DiscountType type, BigDecimal value);

    void updateWindows(long listingId, Instant pickupStart, Instant pickupEnd, Instant sellUntil);

    void updateSellUntil(long listingId, Instant sellUntil);

    /** Copies a product's new dietary tags to its open (active or paused) deals. */
    int updateDietaryTagsForProduct(long productId, String dietaryTags);

    /** Copies a product's approved new name, description and category to its open (active or paused) deals. */
    int updateDetailsForProduct(long productId, String title, String description, com.sheshbazar.model.ProductCategory category);

    /** Increments and returns the new report count. */
    int incrementReportCount(long listingId);

    void resetReportCount(long listingId);

    /** Atomic: UPDATE listings SET box_remaining = box_remaining - ? WHERE id = ? AND box_remaining >= ?. */
    boolean decrementBoxes(long listingId, int quantity);

    void restoreBoxes(long listingId, int quantity);

    int expireByBatch(long batchId);

    /** Marks open listings whose selling window or pickup window has ended as EXPIRED. */
    int expireEnded(Instant now);

    long countActive(Instant now);
}
