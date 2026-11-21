package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingType;
import com.sheshbazar.model.SearchCriteria;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.SortOption;
import com.sheshbazar.repository.ListingQuery;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ShopRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Customer-facing discovery: home sections, search with radius filter (bounding box in SQL + Haversine in Java)
 * and sorting. Only listings that are really available right now are ever returned.
 */
public class MarketplaceService {
    private static final int HOME_SECTION_SIZE = 4;
    private static final double NEARBY_KM = 5;
    private static final Duration EXPIRING_SOON = Duration.ofHours(6);
    private static final int FLASH_PERCENT = 40;

    private final ListingRepository listings;
    private final ShopRepository shops;
    private final SellabilityChecker sellability;
    private final SettingsService settings;
    private final Clock clock;

    public MarketplaceService(ListingRepository listings, ShopRepository shops, SellabilityChecker sellability,
                              SettingsService settings, Clock clock) {
        this.listings = listings;
        this.shops = shops;
        this.sellability = sellability;
        this.settings = settings;
        this.clock = clock;
    }

    public List<Listing> search(SearchCriteria c) {
        Instant now = clock.instant();
        GeoPoint.BoundingBox box = c.origin() != null && c.radiusKm() != null ? c.origin().boundingBox(c.radiusKm()) : null;
        List<Listing> candidates = listings.search(new ListingQuery(c.text(), c.category(), c.type(), c.shopId(), box,
                now, now.plus(settings.stopSellingBuffer()), 300));
        Stream<Listing> stream = candidates.stream().filter(l -> sellability.isSellable(l, now));
        if (c.origin() != null) {
            stream = stream.map(l -> {
                l.setDistanceKm(c.origin().distanceKm(l.getShop().getLocation()));
                return l;
            });
            if (c.radiusKm() != null) {
                stream = stream.filter(l -> l.getDistanceKm() <= c.radiusKm());
            }
        }
        return stream.sorted(c.sort().comparator()).limit(c.limit()).toList();
    }

    /**
     * Live-search suggestions: reservable deals whose title, description or shop name matches, plus the
     * matching shops. Same availability rules as {@link #search}; nearest first when a location is known.
     */
    public Suggestions suggest(String text, GeoPoint origin) {
        String q = text == null ? "" : text.trim();
        if (q.length() < 2) {
            return new Suggestions(List.of(), List.of());
        }
        if (q.length() > 60) {
            q = q.substring(0, 60);
        }
        List<Listing> matches = search(new SearchCriteria(q, null, null, null,
                origin == null ? SortOption.EXPIRING : SortOption.NEAREST, origin, null, 40));
        String lower = q.toLowerCase(java.util.Locale.ROOT);
        List<Listing> deals = matches.stream().limit(6).toList();
        Map<Long, Shop> shops = new LinkedHashMap<>();
        for (Listing l : matches) {
            if (l.getShop().getName().toLowerCase(java.util.Locale.ROOT).contains(lower)) {
                shops.putIfAbsent(l.getShopId(), l.getShop());
            }
        }
        return new Suggestions(deals, shops.values().stream().limit(3).toList());
    }

    /** Deals and shops suggested while the customer types. */
    public record Suggestions(List<Listing> deals, List<Shop> shops) {
    }

    public Home home(GeoPoint origin) {
        Instant now = clock.instant();
        List<Listing> all = search(new SearchCriteria(null, null, null, null, SortOption.EXPIRING, origin, null, 200));
        List<Listing> nearby = origin == null ? List.of() : all.stream()
                .filter(l -> l.getDistanceKm() <= NEARBY_KM)
                .sorted(SortOption.NEAREST.comparator()).limit(HOME_SECTION_SIZE).toList();
        List<Listing> expiring = all.stream()
                .filter(l -> l.remainingAt(now).compareTo(EXPIRING_SOON) <= 0)
                .limit(HOME_SECTION_SIZE).toList();
        List<Listing> flash = all.stream()
                .filter(l -> l.getDiscountPercent() >= FLASH_PERCENT)
                .sorted(SortOption.DISCOUNT.comparator()).limit(HOME_SECTION_SIZE).toList();
        List<Listing> boxes = all.stream().filter(l -> l.getType() == ListingType.RESCUE_BOX)
                .limit(HOME_SECTION_SIZE).toList();
        return new Home(nearby, expiring, flash, boxes, shops.findPopular(6), all.size());
    }

    /** A listing for its detail page, whether or not it is still available (the page explains why). */
    public Listing listing(long id, GeoPoint origin) {
        Listing l = listings.findById(id).orElseThrow(NotFoundException::new);
        if (!l.getShop().isVerified()) {
            throw new NotFoundException();
        }
        if (origin != null) {
            l.setDistanceKm(origin.distanceKm(l.getShop().getLocation()));
        }
        return l;
    }

    public boolean isAvailable(Listing listing) {
        return sellability.isSellable(listing, clock.instant());
    }

    public ShopPage shop(long shopId, GeoPoint origin) {
        Shop shop = shops.findById(shopId).filter(Shop::isVerified).orElseThrow(NotFoundException::new);
        List<Listing> deals = search(new SearchCriteria(null, null, null, null, SortOption.EXPIRING, origin, shopId, 100));
        Double distance = origin == null ? null : origin.distanceKm(shop.getLocation());
        return new ShopPage(shop, deals, distance);
    }

    /** Home page sections. */
    public record Home(List<Listing> nearby, List<Listing> expiringSoon, List<Listing> flashDeals,
                       List<Listing> rescueBoxes, List<Shop> popularStores, int totalAvailable) {
        public List<Listing> getNearby() {
            return nearby;
        }

        public List<Listing> getExpiringSoon() {
            return expiringSoon;
        }

        public List<Listing> getFlashDeals() {
            return flashDeals;
        }

        public List<Listing> getRescueBoxes() {
            return rescueBoxes;
        }

        public List<Shop> getPopularStores() {
            return popularStores;
        }

        public int getTotalAvailable() {
            return totalAvailable;
        }
    }

    /** A shop with its live deals. */
    public record ShopPage(Shop shop, List<Listing> deals, Double distanceKm) {
        public Shop getShop() {
            return shop;
        }

        public List<Listing> getDeals() {
            return deals;
        }

        public Double getDistanceKm() {
            return distanceKm;
        }
    }
}
