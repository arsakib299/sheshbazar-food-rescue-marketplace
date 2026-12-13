package com.sheshbazar.service;

import com.sheshbazar.model.Batch;
import com.sheshbazar.model.CookedStorage;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.RescueBoxListing;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.strategy.DiscountStrategy;
import com.sheshbazar.util.TimeUtil;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Demo sites only (APP_DEMO_RESTOCK=true): keeps a public demo full of deals. Food in this marketplace is close to
 * expiry by design, so seeded demo deals end within hours or days and a demo would soon show "0 deals".
 * <p>
 * For every verified shop, a product (or a Rescue Box title) whose listings have all ended naturally (EXPIRED) and
 * that has no open listing is listed again through the normal seller paths ({@link ListingService#relist} and
 * {@link ListingService#createRescueBox}), so every validation and food-safety cap still applies. Nothing is
 * deleted or changed: each restock only adds a new batch and a new listing; ended listings stay as history.
 * Products the seller deactivated are skipped, removed listings are never used as templates, and a paused listing
 * counts as open (no restock).
 */
public class DemoRestockService {
    private static final Logger LOG = Logger.getLogger(DemoRestockService.class.getName());

    /** A restocked deal lives as long as the original did, but at least a day and at most a week. */
    static final Duration MIN_LIFETIME = Duration.ofHours(24);
    static final Duration MAX_LIFETIME = Duration.ofDays(7);
    /** Longest pause between a deal ending and the same product being listed again. */
    static final Duration MAX_RESTOCK_DELAY = Duration.ofHours(3);
    private static final DateTimeFormatter BATCH_STAMP =
            DateTimeFormatter.ofPattern("yyMMddHHmm", Locale.ROOT).withZone(TimeUtil.DHAKA);

    private final UserRepository users;
    private final ListingRepository listings;
    private final ProductRepository products;
    private final ListingService listingService;
    private final DiscountService discountService;
    private final Clock clock;
    private final Duration minimumGap;
    private Instant lastRun;

    public DemoRestockService(UserRepository users, ListingRepository listings, ProductRepository products,
                              ListingService listingService, DiscountService discountService, Clock clock,
                              Duration minimumGap) {
        this.users = users;
        this.listings = listings;
        this.products = products;
        this.listingService = listingService;
        this.discountService = discountService;
        this.clock = clock;
        this.minimumGap = minimumGap;
    }

    /** Background-job entry point: the scheduler ticks every few seconds, a restock pass runs at most once per gap. */
    public void runIfDue() {
        Instant now = clock.instant();
        if (lastRun != null && now.isBefore(lastRun.plus(minimumGap))) {
            return;
        }
        lastRun = now;
        restockAll();
    }

    /** Restocks every verified shop; returns the number of listings created. One failing item never stops the rest. */
    public int restockAll() {
        int created = 0;
        for (Seller seller : users.findSellers(SellerStatus.VERIFIED)) {
            if (seller.getShop() == null) {
                continue;
            }
            List<Listing> shopListings = listings.findByShop(seller.getShop().getId());
            for (Plan plan : plan(shopListings, clock.instant())) {
                try {
                    if (plan instanceof SinglePlan single) {
                        boolean active = products.findById(single.productId()).map(Product::isActive).orElse(false);
                        if (!active) {
                            continue;
                        }
                        SingleItemListing copy = listingService.relist(seller.getId(), single.templateId(), single.form());
                        applyDiscount(seller.getId(), copy.getId(), single);
                    } else {
                        listingService.createRescueBox(seller.getId(), plan.form());
                    }
                    created++;
                } catch (RuntimeException e) {
                    LOG.log(Level.WARNING, "Demo restock skipped listing template " + plan.templateId()
                            + " of shop " + seller.getShop().getId() + ": " + e.getMessage());
                }
            }
        }
        if (created > 0) {
            LOG.info("Demo restock: listed " + created + " deal(s) again");
        }
        return created;
    }

    /**
     * Gives the new deal the same discount the ended one had, through the normal seller discount form (so it is
     * validated and kept in the discount history). A discount that fails only leaves the deal at full price.
     */
    private void applyDiscount(long sellerId, long listingId, SinglePlan plan) {
        if (plan.discountType() == null || plan.discountType() == DiscountType.NONE || plan.discountValue() == null) {
            return;
        }
        try {
            if (plan.discountType() == DiscountType.PERCENT) {
                discountService.decide(sellerId, listingId, DiscountService.Mode.PERCENT,
                        String.valueOf(plan.discountValue().intValue()), null);
            } else {
                discountService.decide(sellerId, listingId, DiscountService.Mode.FIXED,
                        null, plan.discountValue().toPlainString());
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Demo restock kept full price on listing " + listingId + ": " + e.getMessage());
        }
    }

    /** What to list again for one shop, decided from its listings only (no database access, so it is unit-tested). */
    static List<Plan> plan(List<Listing> shopListings, Instant now) {
        Set<Long> openProducts = new HashSet<>();
        Set<String> openBoxes = new HashSet<>();
        Map<Long, SingleItemListing> lastEndedSingle = new LinkedHashMap<>();
        Map<String, RescueBoxListing> lastEndedBox = new LinkedHashMap<>();
        // Restocks made before discounts were carried over have none; the last ended deal that had one still counts.
        Map<Long, SingleItemListing> lastDiscounted = new HashMap<>();
        Comparator<Listing> byCreated = Comparator.comparing(Listing::getCreatedAt,
                Comparator.nullsFirst(Comparator.naturalOrder()));

        for (Listing l : shopListings) {
            boolean open = l.getStatus() == ListingStatus.ACTIVE || l.getStatus() == ListingStatus.PAUSED;
            if (l instanceof SingleItemListing s) {
                if (open) {
                    openProducts.add(s.getProductId());
                } else if (s.getStatus() == ListingStatus.EXPIRED && s.getBatch() != null) {
                    lastEndedSingle.merge(s.getProductId(), s, (a, b) -> byCreated.compare(a, b) >= 0 ? a : b);
                    if (hasDiscount(s)) {
                        lastDiscounted.merge(s.getProductId(), s, (a, b) -> byCreated.compare(a, b) >= 0 ? a : b);
                    }
                }
            } else if (l instanceof RescueBoxListing box) {
                String key = boxKey(box);
                if (open) {
                    openBoxes.add(key);
                } else if (box.getStatus() == ListingStatus.EXPIRED) {
                    lastEndedBox.merge(key, box, (a, b) -> byCreated.compare(a, b) >= 0 ? a : b);
                }
            }
        }

        List<Plan> plans = new ArrayList<>();
        String batchNumber = "DEMO-" + BATCH_STAMP.format(now);
        lastEndedSingle.forEach((productId, template) -> {
            if (!openProducts.contains(productId) && waitedLongEnough(template, "p" + productId, now)) {
                Batch b = template.getBatch();
                Duration life = lifetime(b.getCreatedAt(), b.getExpiryAt());
                if (template.getFoodType() == FoodType.COOKED && life.compareTo(CookedStorage.LONGEST) > 0) {
                    life = CookedStorage.LONGEST;
                }
                Instant expiry = now.plus(life);
                Map<String, String> form = new HashMap<>();
                form.put("batchNumber", batchNumber);
                form.put("quantity", String.valueOf(Math.max(1, b.getInitialQuantity())));
                form.put("expiryAt", TimeUtil.toLocalInput(expiry));
                form.put("pickupStart", TimeUtil.toLocalInput(now));
                form.put("pickupEnd", TimeUtil.toLocalInput(expiry));
                SingleItemListing source = hasDiscount(template) ? template
                        : lastDiscounted.getOrDefault(productId, template);
                DiscountStrategy d = source.getDiscount();
                plans.add(new SinglePlan(template.getId(), productId, Map.copyOf(form),
                        d == null ? DiscountType.NONE : d.getType(), d == null ? null : d.getValue()));
            }
        });
        lastEndedBox.forEach((key, template) -> {
            if (!openBoxes.contains(key) && waitedLongEnough(template, "b" + key, now)) {
                Instant listedAt = template.getExpiryWindow() == null ? null : template.getExpiryWindow().getListedAt();
                Instant pickupEnd = template.getPickupWindow() == null ? null : template.getPickupWindow().getEnd();
                Instant end = now.plus(lifetime(listedAt, pickupEnd));
                Map<String, String> form = new HashMap<>();
                form.put("title", template.getTitle());
                form.put("description", template.getDescription() == null ? "" : template.getDescription());
                form.put("category", template.getCategory().name());
                form.put("foodType", template.getFoodType().name());
                form.put("boxPrice", template.getFloorPrice().getAmount().toPlainString());
                form.put("minValue", template.getDeclaredMinimumValue().getAmount().toPlainString());
                form.put("count", String.valueOf(Math.max(1, Math.min(50, template.getBoxTotal()))));
                form.put("pickupStart", TimeUtil.toLocalInput(now));
                form.put("pickupEnd", TimeUtil.toLocalInput(end));
                plans.add(new BoxPlan(template.getId(), Map.copyOf(form)));
            }
        });
        return plans;
    }

    /** The original deal's lifetime, kept between {@link #MIN_LIFETIME} and {@link #MAX_LIFETIME}. */
    static Duration lifetime(Instant from, Instant to) {
        Duration d = from == null || to == null ? MIN_LIFETIME : Duration.between(from, to);
        if (d.compareTo(MIN_LIFETIME) < 0) {
            d = MIN_LIFETIME;
        }
        if (d.compareTo(MAX_LIFETIME) > 0) {
            d = MAX_LIFETIME;
        }
        return d.truncatedTo(ChronoUnit.MINUTES);
    }

    /**
     * Each product (or box title) waits its own fixed pause after its deal ends before it is listed again, between 0
     * and {@link #MAX_RESTOCK_DELAY}. Deals that ended together therefore come back, and later end, at different
     * times, so the demo does not show every countdown at the same value.
     */
    static Duration restockDelay(String key) {
        return Duration.ofMinutes(Math.floorMod(key.hashCode() * 31L + 7, MAX_RESTOCK_DELAY.toMinutes() + 1));
    }

    private static boolean waitedLongEnough(Listing template, String key, Instant now) {
        if (template.getExpiryWindow() == null || template.getPickupWindow() == null) {
            return true;
        }
        return !now.isBefore(template.getEndsAt().plus(restockDelay(key)));
    }

    private static boolean hasDiscount(SingleItemListing l) {
        return l.getDiscount() != null && l.getDiscount().getType() != DiscountType.NONE;
    }

    private static String boxKey(RescueBoxListing box) {
        return box.getTitle() == null ? "" : box.getTitle().trim().toLowerCase(Locale.ROOT);
    }

    /** One listing to create again. */
    sealed interface Plan permits SinglePlan, BoxPlan {
        long templateId();

        Map<String, String> form();
    }

    record SinglePlan(long templateId, long productId, Map<String, String> form, DiscountType discountType,
                      BigDecimal discountValue) implements Plan {
    }

    record BoxPlan(long templateId, Map<String, String> form) implements Plan {
    }
}
