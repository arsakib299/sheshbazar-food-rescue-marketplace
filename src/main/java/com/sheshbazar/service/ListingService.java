package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ExpiredBatchException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingFactory;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.policy.FoodSafetyPolicy;
import com.sheshbazar.policy.FoodSafetyPolicyFactory;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Seller-side listing life-cycle: publish a batch, pause/resume, remove, change the pickup window. */
public class ListingService {
    private final ListingRepository listings;
    private final BatchRepository batches;
    private final ProductRepository products;
    private final ShopService shopService;
    private final SettingsService settings;
    private final TransactionManager tx;
    private final Clock clock;

    public ListingService(ListingRepository listings, BatchRepository batches, ProductRepository products,
                          ShopService shopService, SettingsService settings, TransactionManager tx, Clock clock) {
        this.listings = listings;
        this.batches = batches;
        this.products = products;
        this.shopService = shopService;
        this.settings = settings;
        this.tx = tx;
        this.clock = clock;
    }

    public List<Listing> listingsForSeller(long sellerId) {
        return listings.findByShop(shopService.shopOf(sellerId).getId());
    }

    public Listing ownedListing(long sellerId, long listingId) {
        long shopId = shopService.shopOf(sellerId).getId();
        return listings.findById(listingId).filter(l -> l.getShopId() == shopId).orElseThrow(NotFoundException::new);
    }

    /** Publishes a batch as a single-item listing. Only verified sellers may publish. */
    public SingleItemListing publishBatch(long sellerId, long batchId, Map<String, String> form) {
        Seller seller = shopService.seller(sellerId);
        seller.requireVerified();
        Batch batch = batches.findById(batchId).orElseThrow(NotFoundException::new);
        Product product = products.findById(batch.getProductId())
                .filter(p -> p.getShopId() == seller.getShop().getId())
                .orElseThrow(NotFoundException::new);
        if (batch.getListingId() != null) {
            throw new BusinessException("error.alreadyListed");
        }
        Instant now = clock.instant();
        if (batch.getStatus() != BatchStatus.ACTIVE || batch.isSoldOut()) {
            throw new BusinessException("error.batchNotSellable");
        }
        // Food-safety policy caps the selling window (Polymorphism: chosen by food type).
        FoodSafetyPolicy policy = FoodSafetyPolicyFactory.forType(product.getFoodType());
        Instant sellUntil = policy.sellUntil(now, batch.getExpiryAt(), settings.stopSellingBuffer());
        if (!sellUntil.isAfter(now)) {
            throw new ExpiredBatchException(product.getName());
        }
        PickupWindow pickup = parsePickupWindow(form, now, batch.getExpiryAt());
        SingleItemListing listing = ListingFactory.singleItem(product, batch, pickup, new ExpiryWindow(now, sellUntil), now);
        listings.insert(listing);
        return listing;
    }

    /** Validates a pickup window: ends in the future, after it starts, and never after the expiry instant. */
    PickupWindow parsePickupWindow(Map<String, String> form, Instant now, Instant latestEnd) {
        FormValidator v = new FormValidator();
        Instant start = v.dateTime("pickupStart", form.get("pickupStart"));
        Instant end = v.dateTime("pickupEnd", form.get("pickupEnd"));
        if (start != null && end != null) {
            if (!end.isAfter(start)) {
                v.reject("pickupEnd", "validation.pickupOrder");
            } else if (!end.isAfter(now.plus(Duration.ofMinutes(15)))) {
                v.reject("pickupEnd", "validation.pickupPast");
            } else if (latestEnd != null && end.isAfter(latestEnd)) {
                v.reject("pickupEnd", "validation.pickupAfterExpiry");
            } else if (start.isAfter(now.plus(Duration.ofDays(7)))) {
                v.reject("pickupStart", "validation.range");
            }
        }
        v.throwIfInvalid();
        return new PickupWindow(start, end);
    }

    public void updatePickupWindow(long sellerId, long listingId, Map<String, String> form) {
        Listing listing = ownedListing(sellerId, listingId);
        Instant now = clock.instant();
        Instant latestEnd = listing instanceof SingleItemListing s ? s.getBatch().getExpiryAt() : null;
        PickupWindow pickup = parsePickupWindow(form, now, latestEnd);
        listings.updateWindows(listingId, pickup.getStart(), pickup.getEnd(), listing.getExpiryWindow().getSellUntil());
    }

    /** Seller pauses or resumes a listing (State pattern validates the move). */
    public void setPaused(long sellerId, long listingId, boolean paused) {
        tx.run(() -> {
            Listing listing = ownedListing(sellerId, listingId);
            if (!paused && listing.getReportCount() > 0 && listing.getStatus() == ListingStatus.PAUSED
                    && listing.getReportCount() >= settings.reportThreshold()) {
                // Auto-paused by customer reports: only an admin can resume it.
                throw new BusinessException("error.pausedByReports");
            }
            if (!paused) {
                shopService.seller(sellerId).requireVerified();
            }
            ListingStatus next = paused ? ListingStatus.PAUSED : ListingStatus.ACTIVE;
            listing.changeStatus(next);
            listings.updateStatus(listingId, next);
        });
    }

    public void remove(long sellerId, long listingId) {
        tx.run(() -> {
            Listing listing = ownedListing(sellerId, listingId);
            listing.changeStatus(ListingStatus.REMOVED);
            listings.updateStatus(listingId, ListingStatus.REMOVED);
        });
    }

    /** After the admin changes the platform buffer, recompute sell-until for open single-item listings. */
    public int recomputeSellUntil() {
        Duration buffer = settings.stopSellingBuffer();
        int changed = 0;
        for (SingleItemListing l : listings.findOpenSingleItems()) {
            FoodSafetyPolicy policy = FoodSafetyPolicyFactory.forType(l.getFoodType());
            Instant listedAt = l.getExpiryWindow().getListedAt();
            Instant sellUntil = policy.sellUntil(listedAt, l.getBatch().getExpiryAt(), buffer);
            if (!sellUntil.isAfter(listedAt)) {
                sellUntil = listedAt.plusMillis(1);
            }
            if (!sellUntil.equals(l.getExpiryWindow().getSellUntil())) {
                listings.updateSellUntil(l.getId(), sellUntil);
                changed++;
            }
        }
        return changed;
    }
}
