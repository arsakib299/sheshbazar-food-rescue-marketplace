package com.sheshbazar.repository.jdbc;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.PaymentStatus;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.SavingsSummary;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.OrderRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcOrderRepository extends JdbcSupport implements OrderRepository {
    private static final String SELECT = """
            SELECT o.*, sh.name AS shop_name, sh.address AS shop_address, u.full_name AS customer_name, u.mobile AS customer_mobile
            FROM orders o
            JOIN shops sh ON sh.id = o.shop_id
            JOIN users u ON u.id = o.customer_id
            """;

    public JdbcOrderRepository(TransactionManager tx) {
        super(tx);
    }

    @Override
    public Optional<Order> findById(long id) {
        return withItems(query(SELECT + " WHERE o.id = ?", JdbcOrderRepository::map, id)).stream().findFirst();
    }

    @Override
    public long insert(Order o) {
        long id = insert("""
                        INSERT INTO orders (customer_id, shop_id, status, payment_method, payment_status, total, original_total,
                            pickup_code, pickup_start, pickup_end, hold_expires_at, created_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                o.getCustomerId(), o.getShopId(), o.getStatus(), o.getPaymentType(), o.getPaymentStatus(),
                o.getTotal(), o.getOriginalTotal(), o.getPickupCode(), o.getPickupWindow().getStart(),
                o.getPickupWindow().getEnd(), o.getHoldExpiresAt(), o.getCreatedAt());
        o.setId(id);
        for (OrderItem item : o.getItems()) {
            long itemId = insert("""
                            INSERT INTO order_items (order_id, listing_id, batch_id, title, quantity, unit_price, original_unit_price)
                            VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    id, item.getListingId(), item.getBatchId(), item.getTitle(), item.getQuantity(),
                    item.getUnitPrice(), item.getOriginalUnitPrice());
            item.setId(itemId);
            item.setOrderId(id);
        }
        return id;
    }

    @Override
    public List<Order> findByCustomer(long customerId) {
        return withItems(query(SELECT + " WHERE o.customer_id = ? ORDER BY o.created_at DESC LIMIT 100",
                JdbcOrderRepository::map, customerId));
    }

    @Override
    public List<Order> findByShop(long shopId, OrderStatus statusOrNull) {
        if (statusOrNull == null) {
            return withItems(query(SELECT + """
                     WHERE o.shop_id = ?
                     ORDER BY FIELD(o.status, 'CONFIRMED', 'HELD', 'COMPLETED', 'NO_SHOW', 'CANCELLED', 'EXPIRED'),
                              o.created_at DESC LIMIT 200""", JdbcOrderRepository::map, shopId));
        }
        return withItems(query(SELECT + " WHERE o.shop_id = ? AND o.status = ? ORDER BY o.created_at DESC LIMIT 200",
                JdbcOrderRepository::map, shopId, statusOrNull));
    }

    @Override
    public List<Order> findAllForAdmin(OrderStatus statusOrNull) {
        if (statusOrNull == null) {
            return withItems(query(SELECT + " ORDER BY o.created_at DESC LIMIT 200", JdbcOrderRepository::map));
        }
        return withItems(query(SELECT + " WHERE o.status = ? ORDER BY o.created_at DESC LIMIT 200",
                JdbcOrderRepository::map, statusOrNull));
    }

    @Override
    public boolean updateState(Order o, OrderStatus expected) {
        return update("""
                        UPDATE orders SET status = ?, payment_method = ?, payment_status = ?, payment_ref = ?,
                               confirmed_at = ?, completed_at = ? WHERE id = ? AND status = ?""",
                o.getStatus(), o.getPaymentType(), o.getPaymentStatus(), o.getPaymentRef(), o.getConfirmedAt(),
                o.getCompletedAt(), o.getId(), expected) == 1;
    }

    @Override
    public void recordCommission(long orderId, java.math.BigDecimal rate, com.sheshbazar.model.Money amount) {
        update("UPDATE orders SET commission_rate = ?, commission = ? WHERE id = ?", rate, amount, orderId);
    }

    @Override
    public List<Order> findExpiredHolds(Instant now) {
        return withItems(query(SELECT + " WHERE o.status = 'HELD' AND o.hold_expires_at <= ?",
                JdbcOrderRepository::map, now));
    }

    @Override
    public List<Order> findPickupsEndingSoon(Instant now, Instant until) {
        return query(SELECT + " WHERE o.status = 'CONFIRMED' AND o.pickup_reminded_at IS NULL"
                + " AND o.pickup_end > ? AND o.pickup_end <= ?", JdbcOrderRepository::map, now, until);
    }

    @Override
    public boolean markPickupReminded(long orderId, Instant at) {
        return update("UPDATE orders SET pickup_reminded_at = ? WHERE id = ? AND pickup_reminded_at IS NULL",
                at, orderId) == 1;
    }

    @Override
    public List<Order> findUnratedCompleted(Instant from, Instant to) {
        return query(SELECT + " WHERE o.status = 'COMPLETED' AND o.review_prompted_at IS NULL"
                + " AND o.completed_at > ? AND o.completed_at <= ?"
                + " AND NOT EXISTS (SELECT 1 FROM shop_reviews r WHERE r.order_id = o.id)", JdbcOrderRepository::map, from, to);
    }

    @Override
    public boolean markReviewPrompted(long orderId, Instant at) {
        return update("UPDATE orders SET review_prompted_at = ? WHERE id = ? AND review_prompted_at IS NULL",
                at, orderId) == 1;
    }

    @Override
    public Optional<Order> findConfirmedByShopAndCode(long shopId, String pickupCode) {
        return withItems(query(SELECT + " WHERE o.shop_id = ? AND o.pickup_code = ? AND o.status = 'CONFIRMED'",
                JdbcOrderRepository::map, shopId, pickupCode)).stream().findFirst();
    }

    @Override
    public SavingsSummary savingsForCustomer(long customerId) {
        return queryOne("""
                SELECT COALESCE(SUM(o.original_total - o.total), 0) AS saved,
                       COALESCE((SELECT SUM(oi.quantity) FROM order_items oi JOIN orders o2 ON o2.id = oi.order_id
                                 WHERE o2.customer_id = ? AND o2.status = 'COMPLETED'), 0) AS items,
                       COUNT(*) AS cnt
                FROM orders o WHERE o.customer_id = ? AND o.status = 'COMPLETED'""",
                JdbcOrderRepository::mapSavings, customerId, customerId).orElse(SavingsSummary.EMPTY);
    }

    @Override
    public SavingsSummary platformSavings() {
        return queryOne("""
                SELECT COALESCE(SUM(o.original_total - o.total), 0) AS saved,
                       COALESCE((SELECT SUM(oi.quantity) FROM order_items oi JOIN orders o2 ON o2.id = oi.order_id
                                 WHERE o2.status = 'COMPLETED'), 0) AS items,
                       COUNT(*) AS cnt
                FROM orders o WHERE o.status = 'COMPLETED'""",
                JdbcOrderRepository::mapSavings).orElse(SavingsSummary.EMPTY);
    }

    @Override
    public long countAll() {
        return queryLong("SELECT COUNT(*) FROM orders");
    }

    @Override
    public boolean pickupCodeInUse(long shopId, String code) {
        return queryLong("SELECT COUNT(*) FROM orders WHERE shop_id = ? AND pickup_code = ? AND status IN ('HELD', 'CONFIRMED')",
                shopId, code) > 0;
    }

    private static SavingsSummary mapSavings(ResultSet rs) throws SQLException {
        return new SavingsSummary(Money.of(rs.getBigDecimal("saved")), rs.getLong("items"), rs.getLong("cnt"));
    }

    /** Loads all items for the given orders in one query (avoids N+1). */
    private List<Order> withItems(List<Order> orders) {
        if (orders.isEmpty()) {
            return orders;
        }
        String placeholders = String.join(",", Collections.nCopies(orders.size(), "?"));
        Object[] ids = orders.stream().map(Order::getId).toArray();
        Map<Long, List<OrderItem>> byOrder = new HashMap<>();
        for (OrderItem item : query("""
                        SELECT oi.*, l.product_id AS image_product, pi.updated_at AS image_at
                        FROM order_items oi
                        LEFT JOIN listings l ON l.id = oi.listing_id
                        LEFT JOIN product_images pi ON pi.product_id = l.product_id
                        WHERE oi.order_id IN (""" + placeholders + ") ORDER BY oi.id",
                JdbcOrderRepository::mapItem, ids)) {
            byOrder.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(item);
        }
        orders.forEach(o -> o.restoreItems(byOrder.getOrDefault(o.getId(), List.of())));
        return orders;
    }

    private static Order map(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setId(rs.getLong("id"));
        o.setCustomerId(rs.getLong("customer_id"));
        o.setShopId(rs.getLong("shop_id"));
        o.setStatus(enumOf(OrderStatus.class, rs, "status"));
        o.setPaymentType(enumOf(PaymentType.class, rs, "payment_method"));
        o.setPaymentStatus(enumOf(PaymentStatus.class, rs, "payment_status"));
        o.setPaymentRef(rs.getString("payment_ref"));
        o.restoreTotals(money(rs, "total"), money(rs, "original_total"));
        o.setPickupCode(rs.getString("pickup_code"));
        o.setPickupWindow(new PickupWindow(instant(rs, "pickup_start"), instant(rs, "pickup_end")));
        o.setHoldExpiresAt(instant(rs, "hold_expires_at"));
        o.setCreatedAt(instant(rs, "created_at"));
        o.setConfirmedAt(instant(rs, "confirmed_at"));
        o.setCompletedAt(instant(rs, "completed_at"));
        o.setShopName(rs.getString("shop_name"));
        o.setShopAddress(rs.getString("shop_address"));
        o.setCustomerName(rs.getString("customer_name"));
        o.setCustomerMobile(rs.getString("customer_mobile"));
        return o;
    }

    private static OrderItem mapItem(ResultSet rs) throws SQLException {
        OrderItem i = new OrderItem();
        i.setId(rs.getLong("id"));
        i.setOrderId(rs.getLong("order_id"));
        i.setListingId(rs.getLong("listing_id"));
        i.setBatchId(nullableLong(rs, "batch_id"));
        i.setTitle(rs.getString("title"));
        i.setQuantity(rs.getInt("quantity"));
        i.setUnitPrice(money(rs, "unit_price"));
        i.setOriginalUnitPrice(money(rs, "original_unit_price"));
        java.time.Instant imageAt = instant(rs, "image_at");
        if (imageAt != null) {
            i.setImage(rs.getLong("image_product"), imageAt.toEpochMilli());
        }
        return i;
    }
}
