package com.sheshbazar.repository;

import com.sheshbazar.model.Money;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Sellers' weekly report e-mail: who gets it, last week's numbers and which weeks were already sent. */
public interface WeeklyReportRepository {

    /** An approved, active shop whose seller has the weekly e-mail on. */
    record Recipient(long shopId, String shopName, long sellerId, String sellerName, String email) {
    }

    /** One shop's week. Savings = what customers saved against the original prices. */
    record Week(long orders, long items, Money gross, Money savings, Money commission, long noShows) {
        public Money net() {
            return gross.minusOrZero(commission);
        }
    }

    List<Recipient> recipients();

    Week week(long shopId, Instant from, Instant to);

    /** Deals of the shop that can still be ordered at that moment. */
    long liveDeals(long shopId, Instant now);

    /** Records that the week is being sent to the shop; false when it already was (by another run or server). */
    boolean claim(long shopId, LocalDate weekStart, Instant at);

    boolean isEnabled(long shopId);

    void setEnabled(long shopId, boolean on);
}
