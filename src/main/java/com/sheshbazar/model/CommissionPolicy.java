package com.sheshbazar.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The platform's commission on a completed order: a percentage of what the customer paid, taken from the seller's
 * share (customers always pay the listed price). Rounded half-up to the poisha. The rate is fixed on the order when
 * it is completed, so a later change of rate never rewrites past earnings.
 */
public final class CommissionPolicy {
    public static final BigDecimal MAX_PERCENT = new BigDecimal("30");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BigDecimal percent;

    public CommissionPolicy(BigDecimal percent) {
        if (percent == null || percent.signum() < 0 || percent.compareTo(MAX_PERCENT) > 0) {
            throw new IllegalArgumentException("Commission must be between 0 and " + MAX_PERCENT + "%");
        }
        this.percent = percent.stripTrailingZeros().scale() < 0 ? percent.setScale(0) : percent.stripTrailingZeros();
    }

    public BigDecimal getPercent() {
        return percent;
    }

    public Money commissionOn(Money total) {
        return Money.of(total.getAmount().multiply(percent).divide(HUNDRED, 2, RoundingMode.HALF_UP));
    }

    /** What the seller keeps from this order. */
    public Money sellerNet(Money total) {
        return total.minusOrZero(commissionOn(total));
    }
}
