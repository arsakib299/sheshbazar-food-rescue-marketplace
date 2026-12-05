package com.sheshbazar.repository;

import com.sheshbazar.model.Money;
import com.sheshbazar.model.PaymentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Read-only sums over completed orders for seller statements and the admin revenue page. */
public interface EarningsRepository {

    /** One completed order of a shop, newest first. {@code rate} and {@code commission} are null before V7. */
    record Line(long orderId, Instant completedAt, PaymentType payment, Money total, BigDecimal rate, Money commission) {
        public long getOrderId() {
            return orderId;
        }

        public Instant getCompletedAt() {
            return completedAt;
        }

        public PaymentType getPayment() {
            return payment;
        }

        public Money getTotal() {
            return total;
        }

        public BigDecimal getRate() {
            return rate;
        }

        public Money getCommission() {
            return commission == null ? Money.ZERO : commission;
        }

        public boolean isBeforeCommission() {
            return rate == null;
        }

        public Money getNet() {
            return total.minusOrZero(getCommission());
        }
    }

    /** Sums for one shop (or the whole platform) over a period. */
    record Sums(long shopId, String shopName, long orders, Money gross, Money commission) {
        public long getShopId() {
            return shopId;
        }

        public String getShopName() {
            return shopName;
        }

        public long getOrders() {
            return orders;
        }

        public Money getGross() {
            return gross;
        }

        public Money getCommission() {
            return commission;
        }

        public Money getNet() {
            return gross.minusOrZero(commission);
        }
    }

    /** Completed orders and sales of a shop for one Bangladesh day. */
    record Day(java.time.LocalDate date, long orders, Money gross) {
    }

    List<Line> lines(long shopId, Instant from, Instant to);

    /** Days with at least one completed order since {@code from}, grouped by Bangladesh date (UTC+6). */
    List<Day> daily(long shopId, Instant from);

    /** Per shop with at least one completed order in the period, highest commission first. */
    List<Sums> byShop(Instant from, Instant to);

    /** Platform-wide sums (shopId 0, shopName null); {@code from}/{@code to} may be null for all time. */
    Sums total(Instant from, Instant to);
}
