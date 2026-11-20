package com.sheshbazar.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Immutable value object for an amount in Bangladeshi Taka (Encapsulation + constructor validation).
 * Amounts are never negative and always carry two decimals.
 */
public final class Money implements Comparable<Money>, Serializable {
    private static final long serialVersionUID = 1L;

    public static final Money ZERO = new Money(BigDecimal.ZERO);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + amount);
        }
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    // Overloading: three factory methods with different parameter types.
    public static Money of(int taka) {
        return new Money(BigDecimal.valueOf(taka));
    }

    public static Money of(String taka) {
        if (taka == null || taka.isBlank()) {
            throw new IllegalArgumentException("Empty amount");
        }
        return new Money(new BigDecimal(taka.trim()));
    }

    public static Money of(BigDecimal taka) {
        return new Money(taka);
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    /** Subtracts, never going below zero (a discount larger than the price makes it free, not negative). */
    public Money minusOrZero(Money other) {
        BigDecimal r = amount.subtract(other.amount);
        return r.signum() < 0 ? ZERO : new Money(r);
    }

    public Money times(int quantity) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Negative quantity");
        }
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)));
    }

    /** Applies a percentage discount and rounds to the nearest whole taka, as shops in Bangladesh price. */
    public Money discountedByPercent(int percent) {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Percent out of range: " + percent);
        }
        BigDecimal factor = HUNDRED.subtract(BigDecimal.valueOf(percent)).divide(HUNDRED);
        return new Money(amount.multiply(factor).setScale(0, RoundingMode.HALF_UP));
    }

    /** What percentage {@code this} is below {@code original}, rounded down. */
    public int percentBelow(Money original) {
        if (original.amount.signum() == 0 || compareTo(original) >= 0) {
            return 0;
        }
        return original.amount.subtract(amount).multiply(HUNDRED)
                .divide(original.amount, 0, RoundingMode.DOWN).intValue();
    }

    public Money max(Money other) {
        return compareTo(other) >= 0 ? this : other;
    }

    public boolean isLessThan(Money other) {
        return compareTo(other) < 0;
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    /** Display form with the taka sign, dropping ".00" for whole amounts. */
    public String format() {
        BigDecimal stripped = amount.stripTrailingZeros();
        String plain = stripped.scale() <= 0 ? stripped.toBigInteger().toString() : amount.toPlainString();
        return "৳" + plain;
    }

    @Override
    public int compareTo(Money o) {
        return amount.compareTo(o.amount);
    }

    // Overriding: value equality instead of identity.
    @Override
    public boolean equals(Object o) {
        return o instanceof Money m && amount.compareTo(m.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.stripTrailingZeros().hashCode();
    }

    @Override
    public String toString() {
        return format();
    }
}
