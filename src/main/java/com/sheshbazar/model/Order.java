package com.sheshbazar.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A customer's order at one shop: starts as a 15-minute stock hold and ends with pickup by code. */
public class Order {
    private long id;
    private long customerId;
    private long shopId;
    private OrderStatus status = OrderStatus.HELD;
    private PaymentType paymentType;
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;
    private String paymentRef;
    private Money total = Money.ZERO;
    private Money originalTotal = Money.ZERO;
    private String pickupCode;
    private PickupWindow pickupWindow;
    private Instant holdExpiresAt;
    private Instant createdAt;
    private Instant confirmedAt;
    private Instant completedAt;
    private final List<OrderItem> items = new ArrayList<>();
    /** View fields. */
    private String shopName;
    private String shopAddress;
    private String customerName;
    private String customerMobile;

    /** Adds a line and keeps totals consistent (Encapsulation: totals cannot be set independently). */
    public void addItem(OrderItem item) {
        items.add(item);
        total = total.plus(item.getLineTotal());
        originalTotal = originalTotal.plus(item.getOriginalUnitPrice().times(item.getQuantity()));
    }

    /** State pattern: validated status transition. */
    public void changeStatus(OrderStatus next) {
        this.status = status.transitionTo(next);
    }

    public Money getSavings() {
        return originalTotal.minusOrZero(total);
    }

    public int getItemCount() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }

    public boolean isHoldExpiredAt(Instant now) {
        return status == OrderStatus.HELD && !now.isBefore(holdExpiresAt);
    }

    /**
     * Free-cancellation rule, shared by the service and the order page: an unpaid hold can always be cancelled,
     * a confirmed order only until its pickup window starts. Closed orders can never be cancelled (again).
     */
    public boolean isCancellableAt(Instant now) {
        return switch (status) {
            case HELD -> true;
            case CONFIRMED -> pickupWindow != null && now.isBefore(pickupWindow.getStart());
            default -> false;
        };
    }

    public Duration holdRemainingAt(Instant now) {
        Duration d = Duration.between(now, holdExpiresAt);
        return d.isNegative() ? Duration.ZERO : d;
    }

    /** Constant-time comparison so the code cannot be guessed by timing. */
    public boolean matchesPickupCode(String candidate) {
        if (candidate == null || pickupCode == null) {
            return false;
        }
        return MessageDigest.isEqual(pickupCode.getBytes(StandardCharsets.UTF_8),
                candidate.trim().getBytes(StandardCharsets.UTF_8));
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(long customerId) {
        this.customerId = customerId;
    }

    public long getShopId() {
        return shopId;
    }

    public void setShopId(long shopId) {
        this.shopId = shopId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public PaymentType getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(PaymentType paymentType) {
        this.paymentType = paymentType;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getPaymentRef() {
        return paymentRef;
    }

    public void setPaymentRef(String paymentRef) {
        this.paymentRef = paymentRef;
    }

    public Money getTotal() {
        return total;
    }

    public Money getOriginalTotal() {
        return originalTotal;
    }

    /** Used by the mapper when loading persisted totals. */
    public void restoreTotals(Money total, Money originalTotal) {
        this.total = total;
        this.originalTotal = originalTotal;
    }

    public String getPickupCode() {
        return pickupCode;
    }

    public void setPickupCode(String pickupCode) {
        this.pickupCode = pickupCode;
    }

    public PickupWindow getPickupWindow() {
        return pickupWindow;
    }

    public void setPickupWindow(PickupWindow pickupWindow) {
        this.pickupWindow = pickupWindow;
    }

    public Instant getHoldExpiresAt() {
        return holdExpiresAt;
    }

    public void setHoldExpiresAt(Instant holdExpiresAt) {
        this.holdExpiresAt = holdExpiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(Instant confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** Used by the mapper: attaches persisted lines without touching the persisted totals. */
    public void restoreItems(List<OrderItem> loaded) {
        items.clear();
        items.addAll(loaded);
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getShopAddress() {
        return shopAddress;
    }

    public void setShopAddress(String shopAddress) {
        this.shopAddress = shopAddress;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerMobile() {
        return customerMobile;
    }

    public void setCustomerMobile(String customerMobile) {
        this.customerMobile = customerMobile;
    }
}
