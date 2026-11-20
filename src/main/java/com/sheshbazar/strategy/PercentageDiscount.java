package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;

/** Strategy pattern: a percentage off the regular price, chosen by the seller. */
public final class PercentageDiscount implements DiscountStrategy {
    public static final int MAX_PERCENT = 90;
    private final int percent;

    public PercentageDiscount(int percent) {
        if (percent < 1 || percent > MAX_PERCENT) {
            throw new IllegalArgumentException("Percent must be between 1 and " + MAX_PERCENT);
        }
        this.percent = percent;
    }

    @Override
    public Money apply(Money original) {
        return original.discountedByPercent(percent);
    }

    public int getPercent() {
        return percent;
    }

    @Override
    public DiscountType getType() {
        return DiscountType.PERCENT;
    }

    @Override
    public BigDecimal getValue() {
        return BigDecimal.valueOf(percent);
    }
}
