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
import com.sheshbazar.repository.ReviewRepository;
import com.sheshbazar.repository.ShopRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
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
    /** "Expiring soon" first looks 6 hours ahead; if nothing ends that soon it widens, at most to 48 hours. */
    static final int EXPIRING_SOON_HOURS = 6;
    static final int EXPIRING_MAX_HOURS = 48;
    private static final int FLASH_PERCENT = 40;

    private final ListingRepository listings;
    private final ReviewRepository reviews;
    private final ShopRepository shops;
    private final SellabilityChecker sellability;
    private final SettingsService settings;
    private final Clock clock;

    public MarketplaceService(ListingRepository listings, ShopRepository shops, SellabilityChecker sellability,
                              SettingsService settings, Clock clock, ReviewRepository reviews) {
        this.reviews = reviews;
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
                now, now.plus(settings.stopSellingBuffer()), 300, c.diet(), c.freeFrom()));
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
        List<Listing> result = stream.sorted(c.sort().comparator()).limit(c.limit()).toList();
        attachRatings(result.stream().map(Listing::getShop).toList());
        return result;
    }

    /** Puts each shop's average rating on it, with one query for all of them. */
    private void attachRatings(List<Shop> shopList) {
        if (reviews == null || shopList.isEmpty()) {
            return;
        }
        Map<Long, ReviewRepository.Rating> ratings = reviews.ratings(shopList.stream().map(Shop::getId).toList());
        for (Shop s : shopList) {
            ReviewRepository.Rating r = ratings.get(s.getId());
            if (r != null) {
                s.setRating(r.average(), r.count());
            }
        }
    }

    /** One map pin per shop among the deals: its location, number of deals and lowest price (for the map view). */
    public static List<MapPin> mapPins(List<Listing> deals) {
        Map<Long, MapPin> byShop = new LinkedHashMap<>();
        for (Listing l : deals) {
            Shop s = l.getShop();
            if (s == null || s.getLocation() == null) {
                continue;
            }
            MapPin pin = byShop.get(s.getId());
            byShop.put(s.getId(), pin == null
                    ? new MapPin(s.getId(), s.getName(), s.getLocation().getLat(), s.getLocation().getLon(), 1, l.getPayablePrice())
                    : new MapPin(pin.shopId(), pin.name(), pin.lat(), pin.lon(), pin.deals() + 1,
                    l.getPayablePrice().isLessThan(pin.fromPrice()) ? l.getPayablePrice() : pin.fromPrice()));
        }
        return List.copyOf(byShop.values());
    }

    /** A shop on the deals map. */
    public record MapPin(long shopId, String name, double lat, double lon, int deals, com.sheshbazar.model.Money fromPrice) {
        public long getShopId() {
            return shopId;
        }

        public String getName() {
            return name;
        }

        public double getLat() {
            return lat;
        }

        public double getLon() {
            return lon;
        }

        public int getDeals() {
            return deals;
        }

        public com.sheshbazar.model.Money getFromPrice() {
            return fromPrice;
        }
    }

    /** Newest reviews of a shop, for its page. */
    public List<ReviewRepository.Review> latestReviews(long shopId) {
        return reviews == null ? List.of() : reviews.latest(shopId, 10);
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
        int expiringHours = expiringWindowHours(all, now);
        List<Listing> expiring = expiringHours == 0 ? List.of() : all.stream()
                .filter(l -> l.remainingAt(now).compareTo(Duration.ofHours(expiringHours)) <= 0)
                .sorted(Comparator.comparing((Listing l) -> l.remainingAt(now)))
                .limit(HOME_SECTION_SIZE).toList();
        List<Listing> flash = all.stream()
                .filter(l -> l.getDiscountPercent() >= FLASH_PERCENT)
                .sorted(SortOption.DISCOUNT.comparator()).limit(HOME_SECTION_SIZE).toList();
        List<Listing> boxes = all.stream().filter(l -> l.getType() == ListingType.RESCUE_BOX)
                .limit(HOME_SECTION_SIZE).toList();
        List<Shop> popular = shops.findPopular(6);
        attachRatings(popular);
        return new Home(nearby, expiring, expiringHours, flash, boxes, popular, all.size());
    }

    /**
     * How far ahead "Expiring soon" looks, in whole hours: 6 when something ends within 6 hours; otherwise just far
     * enough to take in the next few deals to end (7, 8, ... hours), but never more than 48. 0 = nothing ends within 48.
     */
    static int expiringWindowHours(List<Listing> deals, Instant now) {
        List<Duration> soonest = deals.stream().map(l -> l.remainingAt(now))
                .filter(d -> d.compareTo(Duration.ofHours(EXPIRING_MAX_HOURS)) <= 0)
                .sorted().limit(HOME_SECTION_SIZE).toList();
        if (soonest.isEmpty()) {
            return 0;
        }
        if (soonest.get(0).compareTo(Duration.ofHours(EXPIRING_SOON_HOURS)) <= 0) {
            return EXPIRING_SOON_HOURS;
        }
        Duration last = soonest.get(soonest.size() - 1);
        long hours = last.toHours() + (last.equals(Duration.ofHours(last.toHours())) ? 0 : 1);
        return (int) Math.min(EXPIRING_MAX_HOURS, Math.max(EXPIRING_SOON_HOURS, hours));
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
        attachRatings(List.of(l.getShop()));
        return l;
    }

    public boolean isAvailable(Listing listing) {
        return sellability.isSellable(listing, clock.instant());
    }

    /** Ids of all approved, active shops (for the sitemap). */
    public List<Long> publicShopIds() {
        return shops.findPopular(1000).stream().map(Shop::getId).toList();
    }

    public ShopPage shop(long shopId, GeoPoint origin) {
        Shop shop = shops.findById(shopId).filter(Shop::isVerified).orElseThrow(NotFoundException::new);
        attachRatings(List.of(shop));
        List<Listing> deals = search(new SearchCriteria(null, null, null, null, SortOption.EXPIRING, origin, shopId, 100));
        Double distance = origin == null ? null : origin.distanceKm(shop.getLocation());
        return new ShopPage(shop, deals, distance);
    }

    /** Home page sections. */
    public record Home(List<Listing> nearby, List<Listing> expiringSoon, int expiringHours, List<Listing> flashDeals,
                       List<Listing> rescueBoxes, List<Shop> popularStores, int totalAvailable) {
        public int getExpiringHours() {
            return expiringHours;
        }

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
