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

    List<Order> findExpiredHolds(Instant now);

    Optional<Order> findConfirmedByShopAndCode(long shopId, String pickupCode);

    SavingsSummary savingsForCustomer(long customerId);

    SavingsSummary platformSavings();

    long countAll();

    boolean pickupCodeInUse(long shopId, String code);
}
