package com.sheshbazar.repository;

import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.SavingsSummary;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends Repository<Order> {

    /** Inserts the order and all of its items. */
    long insert(Order order);

    List<Order> findByCustomer(long customerId);

    List<Order> findByShop(long shopId, OrderStatus statusOrNull);

    List<Order> findAllForAdmin(OrderStatus statusOrNull);

    /**
     * Persists status, payment fields and timestamps, but only if the stored status is still {@code expected}
     * (optimistic concurrency between e.g. payment and hold release). Returns false if someone else won.
     */
    boolean updateState(Order order, OrderStatus expected);

    /** Fixes the commission charged on a completed order (rate in percent, amount in taka). */
    void recordCommission(long orderId, java.math.BigDecimal rate, com.sheshbazar.model.Money amount);

    List<Order> findExpiredHolds(Instant now);

    /** Confirmed orders not yet reminded whose pickup window ends after {@code now} and no later than {@code until}. */
    List<Order> findPickupsEndingSoon(Instant now, Instant until);

    /** Records the pickup reminder; false when it was already recorded (by another run or server). */
    boolean markPickupReminded(long orderId, Instant at);

    /** Collected orders without a rating and not yet prompted, completed in {@code (from, to]}. */
    List<Order> findUnratedCompleted(Instant from, Instant to);

    /** Records the rating prompt; false when it was already recorded (by another run or server). */
    boolean markReviewPrompted(long orderId, Instant at);

    Optional<Order> findConfirmedByShopAndCode(long shopId, String pickupCode);

    SavingsSummary savingsForCustomer(long customerId);

    SavingsSummary platformSavings();

    long countAll();

    boolean pickupCodeInUse(long shopId, String code);
}
