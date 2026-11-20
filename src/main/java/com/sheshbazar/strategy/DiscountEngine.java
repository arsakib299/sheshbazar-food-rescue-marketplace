package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Hybrid discount engine: produces system suggestions and price quotes, always respecting the seller's floor.
 * It never stores anything; a discount only takes effect when the seller saves it.
 */
public final class DiscountEngine {

    /** System suggestion from remaining time and (optionally) unsold share of the batch. */
    public Suggestion suggest(Duration remaining, int remainingQty, int initialQty) {
        double pressure = initialQty <= 0 ? 0 : Math.min(1.0, Math.max(0.0, (double) remainingQty / initialQty));
        TimeLadderDiscount ladder = new TimeLadderDiscount(remaining, pressure);
        return new Suggestion(ladder.getPercent(), ladder.isPressureApplied());
    }

    /** Applies a strategy and clamps the result to the floor (the floor is never crossed). */
    public PriceQuote quote(Money original, Money floor, DiscountStrategy strategy) {
        Money discounted = strategy.apply(original);
        boolean floorApplied = discounted.isLessThan(floor);
        Money finalPrice = floorApplied ? floor : discounted;
        return new PriceQuote(original, finalPrice, floorApplied, finalPrice.percentBelow(original));
    }

    /** Factory method: rebuilds the stored strategy of a listing. */
    public static DiscountStrategy strategyFor(DiscountType type, BigDecimal value) {
        return switch (type) {
            case NONE -> NoDiscount.INSTANCE;
            case PERCENT -> new PercentageDiscount(value.intValue());
            case FIXED -> new FixedAmountDiscount(Money.of(value));
        };
    }

    /** Immutable suggestion shown to the seller. */
    public record Suggestion(int percent, boolean stockPressureApplied) {
        public boolean isPresent() {
            return percent > 0;
        }

        public int getPercent() {
            return percent;
        }

        public boolean isStockPressureApplied() {
            return stockPressureApplied;
        }
    }

    /** Immutable price preview, including the seller's earnings per unit. */
    public record PriceQuote(Money original, Money finalPrice, boolean floorApplied, int effectivePercent) {
        public Money getEarningsPerUnit() {
            return finalPrice;
        }

        public Money getOriginal() {
            return original;
        }

        public Money getFinalPrice() {
            return finalPrice;
        }

        public boolean isFloorApplied() {
            return floorApplied;
        }

        public int getEffectivePercent() {
            return effectivePercent;
        }

        public Money earningsFor(int quantity) {
            return finalPrice.times(quantity);
        }
    }
}
