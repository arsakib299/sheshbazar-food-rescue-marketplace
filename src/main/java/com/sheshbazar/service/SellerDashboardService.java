package com.sheshbazar.service;

import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.Seller;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.DiscountRuleRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.OrderRepository;
import com.sheshbazar.strategy.DiscountEngine;
import com.sheshbazar.strategy.PercentageDiscount;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Builds the seller's "Today's actions" panel: what to discount, what is expiring, which holds are ending. */
public class SellerDashboardService {
    private static final Duration EXPIRING_WINDOW = Duration.ofHours(24);
    private static final Duration HOLD_WARNING = Duration.ofMinutes(10);

    private final ShopService shopService;
    private final ListingRepository listings;
    private final BatchRepository batches;
    private final OrderRepository orders;
    private final DiscountRuleRepository rules;
    private final DiscountService discountService;
    private final DiscountEngine engine;
    private final Clock clock;

    public SellerDashboardService(ShopService shopService, ListingRepository listings, BatchRepository batches,
                                  OrderRepository orders, DiscountRuleRepository rules, DiscountService discountService,
                                  DiscountEngine engine, Clock clock) {
        this.shopService = shopService;
        this.listings = listings;
        this.batches = batches;
        this.orders = orders;
        this.rules = rules;
        this.discountService = discountService;
        this.engine = engine;
        this.clock = clock;
    }

    public Dashboard dashboard(long sellerId) {
        Seller seller = shopService.seller(sellerId);
        long shopId = seller.getShop().getId();
        Instant now = clock.instant();

        List<Listing> shopListings = listings.findByShop(shopId);
        Map<Long, Integer> answered = rules.answeredSuggestions(shopId);
        List<DiscountPrompt> discountNow = new ArrayList<>();
        int live = 0;
        for (Listing l : shopListings) {
            if (l.getStatus() == ListingStatus.ACTIVE && l.isAvailableAt(now)) {
                live++;
            }
            if (l instanceof SingleItemListing s && l.getStatus() == ListingStatus.ACTIVE && !l.isSoldOut()) {
                DiscountEngine.Suggestion suggestion = discountService.suggestionFor(s, now);
                int current = s.getDiscountPercent();
                int alreadyAnswered = answered.getOrDefault(s.getId(), 0);
                // Prompt only when the ladder reached a step the seller has not responded to yet.
                if (suggestion.isPresent() && suggestion.percent() > current && suggestion.percent() > alreadyAnswered) {
                    discountNow.add(new DiscountPrompt(s, suggestion, engine.quote(s.getOriginalPrice(), s.getFloorPrice(),
                            new PercentageDiscount(suggestion.percent()))));
                }
            }
        }
        discountNow.sort(Comparator.comparing(p -> p.listing().getEndsAt()));

        List<Batch> expiringSoon = batches.findByShop(shopId).stream()
                .filter(b -> b.getStatus() == BatchStatus.ACTIVE || b.getStatus() == BatchStatus.PAUSED)
                .filter(b -> !b.isExpiredAt(now) && b.remainingAt(now).compareTo(EXPIRING_WINDOW) <= 0)
                .filter(b -> b.getQuantity() > 0)
                .sorted(Comparator.comparing(Batch::getExpiryAt))
                .toList();

        List<Order> held = orders.findByShop(shopId, OrderStatus.HELD);
        List<Order> holdsEnding = held.stream()
                .filter(o -> o.holdRemainingAt(now).compareTo(HOLD_WARNING) <= 0)
                .sorted(Comparator.comparing(Order::getHoldExpiresAt))
                .toList();
        List<Order> awaitingPickup = orders.findByShop(shopId, OrderStatus.CONFIRMED).stream()
                .sorted(Comparator.comparing(o -> o.getPickupWindow().getEnd()))
                .toList();

        return new Dashboard(seller, discountNow, expiringSoon, holdsEnding, held.size(), awaitingPickup, live);
    }

    /** A listing where the ladder suggests a deeper discount, with the price preview. */
    public record DiscountPrompt(SingleItemListing listing, DiscountEngine.Suggestion suggestion,
                                 DiscountEngine.PriceQuote quote) {
        public SingleItemListing getListing() {
            return listing;
        }

        public DiscountEngine.Suggestion getSuggestion() {
            return suggestion;
        }

        public DiscountEngine.PriceQuote getQuote() {
            return quote;
        }
    }

    /** View model of the dashboard. */
    public record Dashboard(Seller seller, List<DiscountPrompt> discountNow, List<Batch> expiringSoon,
                            List<Order> holdsEnding, int heldCount, List<Order> awaitingPickup, int liveListings) {
        public Seller getSeller() {
            return seller;
        }

        public List<DiscountPrompt> getDiscountNow() {
            return discountNow;
        }

        public List<Batch> getExpiringSoon() {
            return expiringSoon;
        }

        public List<Order> getHoldsEnding() {
            return holdsEnding;
        }

        public int getHeldCount() {
            return heldCount;
        }

        public List<Order> getAwaitingPickup() {
            return awaitingPickup;
        }

        public int getLiveListings() {
            return liveListings;
        }

        public boolean isAllClear() {
            return discountNow.isEmpty() && expiringSoon.isEmpty() && holdsEnding.isEmpty() && awaitingPickup.isEmpty();
        }
    }
}
