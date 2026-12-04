package com.sheshbazar.model;

import java.math.BigDecimal;

/**
 * Who owes whom for a period. Online payments are collected by the platform, which owes the seller the order total
 * minus commission; cash on pickup is collected by the seller, who owes the platform the commission. The two are
 * netted into one balance.
 */
public record Settlement(Money onlineCollected, Money onlineCommission, Money cashCollected, Money cashCommission) {

    /** Direction of the net balance. */
    public enum Direction { PLATFORM_PAYS_SELLER, SELLER_PAYS_PLATFORM, SETTLED }

    /** Platform to seller: online money minus the commission on it. */
    public Money getPayoutForOnline() {
        return onlineCollected.minusOrZero(onlineCommission);
    }

    public Money getCashCommissionDue() {
        return cashCommission;
    }

    private BigDecimal net() {
        return getPayoutForOnline().getAmount().subtract(cashCommission.getAmount());
    }

    public Direction getDirection() {
        int sign = net().signum();
        return sign > 0 ? Direction.PLATFORM_PAYS_SELLER : sign < 0 ? Direction.SELLER_PAYS_PLATFORM : Direction.SETTLED;
    }

    /** Size of the net balance (always positive; see {@link #getDirection()}). */
    public Money getBalance() {
        return Money.of(net().abs());
    }

    public Money getOnlineCollected() {
        return onlineCollected;
    }

    public Money getOnlineCommission() {
        return onlineCommission;
    }

    public Money getCashCollected() {
        return cashCollected;
    }

    public Money getCashCommission() {
        return cashCommission;
    }
}
