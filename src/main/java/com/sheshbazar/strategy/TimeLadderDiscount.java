package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Strategy pattern: the system's suggestion ladder based on time left before expiry
 * (72h 10%, 48h 20%, 24h 30%, 12h 40%, 6h 50%), with an optional stock-pressure bump.
 * It is only ever a suggestion: a seller must accept it before it is stored as a {@link PercentageDiscount}.
 */
public final class TimeLadderDiscount implements DiscountStrategy {
    /** Fraction of the batch still unsold above which the stock-pressure bump applies. */
    public static final double PRESSURE_THRESHOLD = 0.7;
    public static final int PRESSURE_BONUS = 10;
    public static final int MAX_SUGGESTED = 60;

    private final int percent;
    private final boolean pressureApplied;

    public TimeLadderDiscount(Duration remaining) {
        this(remaining, 0.0);
    }

    /** @param stockPressure share of the initial quantity still unsold, 0.0 to 1.0 */
    public TimeLadderDiscount(Duration remaining, double stockPressure) {
        if (remaining.isNegative()) {
            throw new IllegalArgumentException("Remaining time cannot be negative");
        }
        if (stockPressure < 0 || stockPressure > 1) {
            throw new IllegalArgumentException("Stock pressure must be between 0 and 1");
        }
        int base = basePercent(remaining);
        boolean pressure = base > 0 && stockPressure > PRESSURE_THRESHOLD;
        this.percent = pressure ? Math.min(base + PRESSURE_BONUS, MAX_SUGGESTED) : base;
        this.pressureApplied = pressure;
    }

    static int basePercent(Duration remaining) {
        long minutes = remaining.toMinutes();
        if (minutes <= 6 * 60) {
            return 50;
        }
        if (minutes <= 12 * 60) {
            return 40;
        }
        if (minutes <= 24 * 60) {
            return 30;
        }
        if (minutes <= 48 * 60) {
            return 20;
        }
        if (minutes <= 72 * 60) {
            return 10;
        }
        return 0;
    }

    @Override
    public Money apply(Money original) {
        return percent == 0 ? original : original.discountedByPercent(percent);
    }

    public int getPercent() {
        return percent;
    }

    public boolean isPressureApplied() {
        return pressureApplied;
    }

    @Override
    public DiscountType getType() {
        return percent == 0 ? DiscountType.NONE : DiscountType.PERCENT;
    }

    @Override
    public BigDecimal getValue() {
        return BigDecimal.valueOf(percent);
    }
}
