package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ExpiredBatchException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingFactory;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.RescueBoxListing;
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
    private final CatalogService catalogService;
    private final SettingsService settings;
    private final TransactionManager tx;
    private final Clock clock;

    public ListingService(ListingRepository listings, BatchRepository batches, ProductRepository products,
                          ShopService shopService, CatalogService catalogService, SettingsService settings,
                          TransactionManager tx, Clock clock) {
        this.listings = listings;
        this.batches = batches;
        this.products = products;
        this.shopService = shopService;
        this.catalogService = catalogService;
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
            } else if (!end.isAfter(now.plus(Duration.ofMinutes(30)))) {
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

    /**
     * Relists a template listing with a fresh batch. Uses the {@link SingleItemListing} copy constructor;
     * the batch and the listing are created in one transaction.
     */
    public SingleItemListing relist(long sellerId, long templateId, Map<String, String> form) {
        shopService.seller(sellerId).requireVerified();
        Listing template = ownedListing(sellerId, templateId);
        if (!(template instanceof SingleItemListing single)) {
            throw new BusinessException("error.boxFixedPrice");
        }
        return tx.inTransaction(() -> {
            Batch batch = catalogService.addBatch(sellerId, single.getProductId(), form);
            Instant now = clock.instant();
            FoodSafetyPolicy policy = FoodSafetyPolicyFactory.forType(single.getFoodType());
            Instant sellUntil = policy.sellUntil(now, batch.getExpiryAt(), settings.stopSellingBuffer());
            if (!sellUntil.isAfter(now)) {
                boolean cooked = single.getFoodType() == FoodType.COOKED;
                throw ValidationException.of(cooked && CatalogService.usesOwnHours(form) ? "keptHours"
                        : cooked && CatalogService.usesCookingTime(form) ? "cookedAt" : "expiryAt", "validation.expiryTooSoon");
            }
            PickupWindow pickup = parsePickupWindow(form, now, batch.getExpiryAt());
            SingleItemListing copy = new SingleItemListing(single); // Copy constructor
            copy.setBatch(batch);
            copy.setPickupWindow(pickup);
            copy.setExpiryWindow(new ExpiryWindow(now, sellUntil));
            copy.setCreatedAt(now);
            listings.insert(copy);
            return copy;
        });
    }

    /** Creates a fixed-price mystery bundle with a declared minimum value, a count and a pickup window. */
    public RescueBoxListing createRescueBox(long sellerId, Map<String, String> form) {
        Seller seller = shopService.seller(sellerId);
        seller.requireVerified();
        FormValidator v = new FormValidator();
        String title = v.required("title", form.get("title"), 120);
        String description = v.optional("description", form.get("description"), 500);
        ProductCategory category = v.enumValue("category", ProductCategory.class, form.get("category"));
        FoodType foodType = v.enumValue("foodType", FoodType.class, ProductCategory.itemType(category, form.get("foodType")));
        if (category != null && foodType != null && !category.fits(foodType)) {
            v.reject("foodType", "validation.choice");
        }
        Money price = v.money("boxPrice", form.get("boxPrice"), false);
        Money value = v.money("minValue", form.get("minValue"), false);
        int count = v.intRange("count", form.get("count"), 1, 50);
        com.sheshbazar.model.DietaryTags tags = v.dietaryTags("diet", form.get("dietaryTags"));
        if (price != null && value != null && !price.isLessThan(value)) {
            v.reject("minValue", "validation.boxValue");
        }
        v.throwIfInvalid();
        Instant now = clock.instant();
        PickupWindow pickup = parsePickupWindow(form, now, null);
        FoodSafetyPolicy policy = FoodSafetyPolicyFactory.forType(foodType);
        // The box is sold until the safety cap or until shortly before pickup closes, whichever is first.
        Instant sellUntil = policy.sellUntil(now, pickup.getEnd(), settings.stopSellingBuffer());
        if (!sellUntil.isAfter(now)) {
            throw ValidationException.of("pickupEnd", "validation.pickupTooSoon");
        }
        RescueBoxListing box = ListingFactory.rescueBox(seller.getShop().getId(), title, description, category, foodType,
                price, value, count, pickup, new ExpiryWindow(now, sellUntil), now);
        box.setDietaryTags(tags);
        listings.insert(box);
        return box;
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
