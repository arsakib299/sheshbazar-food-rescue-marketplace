package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;

import java.math.BigDecimal;

/** Strategy pattern: interchangeable ways of turning a regular price into a discounted price. */
public interface DiscountStrategy {

    /** Discounted price before the seller's floor is applied. */
    Money apply(Money original);

    /** How the strategy is stored on a listing. */
    DiscountType getType();

    /** Stored value: percent for PERCENT, taka for FIXED, 0 for NONE. */
    BigDecimal getValue();
}
