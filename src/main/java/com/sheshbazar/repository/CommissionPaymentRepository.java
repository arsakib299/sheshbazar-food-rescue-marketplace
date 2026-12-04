package com.sheshbazar.repository;

import com.sheshbazar.model.Money;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;

/** Commission a shop has paid the platform for a month, as recorded by the admin. */
public interface CommissionPaymentRepository {

    record Payment(long shopId, YearMonth period, Money amount, Instant paidAt, String note) {
        public Money getAmount() {
            return amount;
        }

        public Instant getPaidAt() {
            return paidAt;
        }

        public String getNote() {
            return note;
        }
    }

    Optional<Payment> find(long shopId, YearMonth period);

    /** Payments recorded for a month, keyed by shop id. */
    Map<Long, Payment> findByPeriod(YearMonth period);

    /** Records (or replaces) the payment for a shop and month. */
    void save(long shopId, YearMonth period, Money amount, Instant paidAt, long adminId, String note);
}
