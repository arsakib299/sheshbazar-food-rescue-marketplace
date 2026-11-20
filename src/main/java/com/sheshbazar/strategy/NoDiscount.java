package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;

/** Strategy pattern (null object): the regular price, used until the seller consents to a discount. */
public final class NoDiscount implements DiscountStrategy {
    public static final NoDiscount INSTANCE = new NoDiscount();

    private NoDiscount() {
    }

    @Override
    public Money apply(Money original) {
        return original;
    }

    @Override
    public DiscountType getType() {
        return DiscountType.NONE;
    }

    @Override
    public BigDecimal getValue() {
        return BigDecimal.ZERO;
    }
}
