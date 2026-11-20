package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.DiscountDecision;
import com.sheshbazar.model.DiscountRule;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.DiscountRuleRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.strategy.DiscountEngine;
import com.sheshbazar.strategy.DiscountStrategy;
import com.sheshbazar.strategy.FixedAmountDiscount;
import com.sheshbazar.strategy.NoDiscount;
import com.sheshbazar.strategy.PercentageDiscount;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Hybrid discounting: the system suggests, the seller decides. Nothing here changes a price unless the
 * seller submits a decision; every decision is kept in discount_rules.
 */
public class DiscountService {
    /** What the seller chose on the discount form. */
    public enum Mode { ACCEPT, PERCENT, FIXED, REJECT, NONE }

    private final DiscountEngine engine;
    private final ListingService listingService;
    private final ListingRepository listings;
    private final DiscountRuleRepository rules;
    private final TransactionManager tx;
    private final Clock clock;

    public DiscountService(DiscountEngine engine, ListingService listingService, ListingRepository listings,
                           DiscountRuleRepository rules, TransactionManager tx, Clock clock) {
        this.engine = engine;
        this.listingService = listingService;
        this.listings = listings;
        this.rules = rules;
        this.tx = tx;
        this.clock = clock;
    }

    /** System suggestion for a single-item listing, based on time left before the batch expires and unsold stock. */
    public DiscountEngine.Suggestion suggestionFor(SingleItemListing listing, Instant now) {
        return engine.suggest(listing.getBatch().remainingAt(now), listing.getBatch().getQuantity(),
                listing.getBatch().getInitialQuantity());
    }

    public ListingDetail detail(long sellerId, long listingId) {
        Listing listing = listingService.ownedListing(sellerId, listingId);
        if (listing instanceof SingleItemListing single) {
            DiscountEngine.Suggestion suggestion = suggestionFor(single, clock.instant());
            DiscountEngine.PriceQuote suggestedQuote = suggestion.isPresent()
                    ? engine.quote(single.getOriginalPrice(), single.getFloorPrice(), new PercentageDiscount(suggestion.percent()))
                    : null;
            return new ListingDetail(listing, suggestion, suggestedQuote, rules.findByListing(listingId));
        }
        return new ListingDetail(listing, null, null, List.of());
    }

    public void decide(long sellerId, long listingId, Mode mode, String percentValue, String amountValue) {
        tx.run(() -> {
            Listing listing = listingService.ownedListing(sellerId, listingId);
            if (!(listing instanceof SingleItemListing single)) {
                throw new BusinessException("error.boxFixedPrice");
            }
            if (listing.getStatus() == ListingStatus.EXPIRED || listing.getStatus() == ListingStatus.REMOVED) {
                throw new BusinessException("error.listingClosed");
            }
            DiscountEngine.Suggestion suggestion = suggestionFor(single, clock.instant());
            Integer suggested = suggestion.isPresent() ? suggestion.percent() : null;
            DiscountStrategy strategy;
            DiscountDecision decision;
            switch (mode) {
                case ACCEPT -> {
                    if (!suggestion.isPresent()) {
                        throw new BusinessException("error.noSuggestion");
                    }
                    strategy = new PercentageDiscount(suggestion.percent());
                    decision = DiscountDecision.ACCEPTED;
                }
                case PERCENT -> {
                    FormValidator v = new FormValidator();
                    int pct = v.intRange("percent", percentValue, 1, PercentageDiscount.MAX_PERCENT);
                    v.throwIfInvalid();
                    strategy = new PercentageDiscount(pct);
                    decision = suggested == null ? DiscountDecision.CUSTOM
                            : (pct == suggested ? DiscountDecision.ACCEPTED : DiscountDecision.MODIFIED);
                }
                case FIXED -> {
                    FormValidator v = new FormValidator();
                    Money amount = v.money("amount", amountValue, false);
                    if (amount != null && !amount.isLessThan(single.getOriginalPrice())) {
                        v.reject("amount", "validation.discountTooLarge");
                    }
                    v.throwIfInvalid();
                    strategy = new FixedAmountDiscount(amount);
                    decision = DiscountDecision.CUSTOM;
                }
                case REJECT -> {
                    // Keep the current price; remember that this suggestion level was answered.
                    strategy = single.getDiscount();
                    decision = DiscountDecision.REJECTED;
                }
                case NONE -> {
                    strategy = NoDiscount.INSTANCE;
                    decision = DiscountDecision.REMOVED;
                }
                default -> throw new IllegalStateException();
            }
            if (mode != Mode.REJECT) {
                listings.updateDiscount(listingId, strategy.getType(), strategy.getValue());
            }
            rules.insert(new DiscountRule(0, listingId, decision, suggested, strategy.getType(), strategy.getValue(),
                    sellerId, clock.instant()));
        });
    }

    /** Parses the mode from the form; unknown values are rejected as a validation error. */
    public static Mode parseMode(String value) {
        try {
            return Mode.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ValidationException.of("mode", "validation.choice");
        }
    }

    /** Everything the seller's listing page shows. */
    public record ListingDetail(Listing listing, DiscountEngine.Suggestion suggestion,
                                DiscountEngine.PriceQuote suggestedQuote, List<DiscountRule> history) {
        public Listing getListing() {
            return listing;
        }

        public DiscountEngine.Suggestion getSuggestion() {
            return suggestion;
        }

        public DiscountEngine.PriceQuote getSuggestedQuote() {
            return suggestedQuote;
        }

        public List<DiscountRule> getHistory() {
            return history;
        }
    }
}
