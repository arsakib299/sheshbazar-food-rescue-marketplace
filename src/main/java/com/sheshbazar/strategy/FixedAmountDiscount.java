package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;

/** Strategy pattern: a fixed taka amount off the regular price. */
public final class FixedAmountDiscount implements DiscountStrategy {
    private final Money amount;

    public FixedAmountDiscount(Money amount) {
        if (amount.isZero()) {
            throw new IllegalArgumentException("Discount amount must be positive");
        }
        this.amount = amount;
    }

    @Override
    public Money apply(Money original) {
        return original.minusOrZero(amount);
    }

    @Override
    public DiscountType getType() {
        return DiscountType.FIXED;
    }

    @Override
    public BigDecimal getValue() {
        return amount.getAmount();
    }
}
