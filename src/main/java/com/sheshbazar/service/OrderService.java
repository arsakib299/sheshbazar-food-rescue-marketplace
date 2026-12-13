package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ExpiredBatchException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Cart;
import com.sheshbazar.model.CommissionPolicy;
import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.PaymentStatus;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.SavingsSummary;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.policy.NoShowPolicy;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.OrderRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.service.payment.PaymentMethod;
import com.sheshbazar.service.payment.PaymentMethodFactory;
import com.sheshbazar.service.payment.PaymentResult;
import com.sheshbazar.util.SecureCodes;
import com.sheshbazar.util.TimeUtil;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Order life-cycle: checkout creates a 15-minute stock hold (HELD), payment confirms it (CONFIRMED) and a
 * 6-digit code completes the pickup (COMPLETED). Holds that are not paid in time are released by the scheduler.
 */
public class OrderService {
    private static final Logger LOG = Logger.getLogger(OrderService.class.getName());

    private final ListingRepository listings;
    private final OrderRepository orders;
    private final UserRepository users;
    private final ShopService shopService;
    private final StockReserver stock;
    private final SellabilityChecker sellability;
    private final SettingsService settings;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;
    /** Optional: invite rewards (commission-free months). Null in tests that do not need it. */
    private ReferralService referrals;

    public OrderService(ListingRepository listings, OrderRepository orders, UserRepository users, ShopService shopService,
                        StockReserver stock, SellabilityChecker sellability, SettingsService settings, Notifier notifier,
                        TransactionManager tx, Clock clock) {
        this.listings = listings;
        this.orders = orders;
        this.users = users;
        this.shopService = shopService;
        this.stock = stock;
        this.sellability = sellability;
        this.settings = settings;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    public void setReferrals(ReferralService referrals) {
        this.referrals = referrals;
    }

    // ------------------------------------------------------------------ customer side

    /**
     * Re-validates every cart line, atomically takes the stock and creates one HELD order per shop.
     * Any failure rolls back all stock taken by this checkout.
     */
    public List<Order> checkout(long customerId, Cart cart) {
        if (cart.isEmpty()) {
            throw new BusinessException("error.cartEmpty");
        }
        Customer customer = customer(customerId);
        if (!customer.isActive()) {
            throw new BusinessException("error.accountDisabled");
        }
        // No way to pay (Cash on Pickup turned off after repeated no-shows): stop before stock is reserved.
        if (PaymentMethodFactory.availableFor(customer).isEmpty()) {
            throw new BusinessException("error.noPaymentMethod");
        }
        Instant now = clock.instant();
        List<Order> created = tx.inTransaction(() -> {
            Map<Long, Order> byShop = new LinkedHashMap<>();
            for (Map.Entry<Long, Integer> line : cart.getItems().entrySet()) {
                Listing listing = listings.findById(line.getKey()).orElseThrow(() -> new BusinessException("error.itemGone"));
                int qty = line.getValue();
                sellability.requireSellable(listing, now, qty);
                stock.reserve(listing, qty); // atomic conditional UPDATE
                Order order = byShop.computeIfAbsent(listing.getShopId(), shopId -> newHeldOrder(customerId, listing, now));
                order.setPickupWindow(intersect(order.getPickupWindow(), listing.getPickupWindow(), listing));
                Long batchId = listing instanceof SingleItemListing s ? s.getBatch().getId() : null;
                // Price is computed on the server and frozen into the order item.
                order.addItem(new OrderItem(listing.getId(), batchId, listing.getTitle(), qty,
                        listing.getPayablePrice(), listing.getOriginalPrice()));
            }
            for (Order order : byShop.values()) {
                order.setPickupCode(uniquePickupCode(order.getShopId()));
                orders.insert(order);
            }
            return new ArrayList<>(byShop.values());
        });
        cart.clear();
        return created;
    }

    private Order newHeldOrder(long customerId, Listing listing, Instant now) {
        Order o = new Order();
        o.setCustomerId(customerId);
        o.setShopId(listing.getShopId());
        o.setShopName(listing.getShop().getName());
        o.setStatus(OrderStatus.HELD);
        o.setPaymentStatus(PaymentStatus.UNPAID);
        o.setPickupWindow(listing.getPickupWindow());
        o.setHoldExpiresAt(now.plus(settings.holdDuration()));
        o.setCreatedAt(now);
        return o;
    }

    /** One pickup trip per shop, so the item windows must overlap. */
    private static PickupWindow intersect(PickupWindow a, PickupWindow b, Listing listing) {
        Instant start = a.getStart().isAfter(b.getStart()) ? a.getStart() : b.getStart();
        Instant end = a.getEnd().isBefore(b.getEnd()) ? a.getEnd() : b.getEnd();
        if (!end.isAfter(start)) {
            throw new BusinessException("error.pickupMismatch", listing.getShop().getName());
        }
        return new PickupWindow(start, end);
    }

    private String uniquePickupCode(long shopId) {
        for (int i = 0; i < 25; i++) {
            String code = SecureCodes.digits(6);
            if (!orders.pickupCodeInUse(shopId, code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not allocate a pickup code");
    }

    /** Pays for a held order; re-checks hold time and expiry first (checkout re-validation). */
    public Order pay(long customerId, long orderId, PaymentType type) {
        Instant now = clock.instant();
        Order order = ownOrder(customerId, orderId);
        if (order.getStatus() != OrderStatus.HELD) {
            throw new BusinessException("error.orderNotHeld");
        }
        if (order.isHoldExpiredAt(now)) {
            releaseHold(order, OrderStatus.EXPIRED);
            throw new BusinessException("error.holdExpired");
        }
        // A page left open must not confirm an order (and hand out a pickup code) once pickup is over.
        if (order.getPickupWindow().hasEnded(now)) {
            releaseHold(order, OrderStatus.EXPIRED);
            throw new BusinessException("error.orderPickupEnded", TimeUtil.formatDateTime(order.getPickupWindow().getEnd()));
        }
        for (OrderItem item : order.getItems()) {
            Listing listing = listings.findById(item.getListingId()).orElseThrow(NotFoundException::new);
            if (listing.getPickupWindow().hasEnded(now)) { // the seller may have shortened the window since
                releaseHold(order, OrderStatus.EXPIRED);
                throw new BusinessException("error.orderPickupEnded", TimeUtil.formatDateTime(listing.getPickupWindow().getEnd()));
            }
            if (listing instanceof SingleItemListing single) {
                try {
                    sellability.requireBatchSafe(single, now);
                } catch (ExpiredBatchException e) {
                    releaseHold(order, OrderStatus.CANCELLED);
                    throw e;
                }
            }
        }
        Customer customer = customer(customerId);
        PaymentMethod method = type == null ? null : PaymentMethodFactory.forType(type);
        if (method == null || !method.isAvailableFor(customer)) {
            throw new BusinessException("error.paymentUnavailable");
        }
        return tx.inTransaction(() -> {
            // Polymorphism: Cash on Pickup and Simulated Online behave differently behind one interface.
            PaymentResult result = method.process(order, now);
            order.changeStatus(OrderStatus.CONFIRMED);
            order.setPaymentType(method.getType());
            order.setPaymentStatus(result.status());
            order.setPaymentRef(result.reference());
            order.setConfirmedAt(now);
            if (!orders.updateState(order, OrderStatus.HELD)) {
                throw new BusinessException("error.holdExpired");
            }
            notifier.send(customerId, "notify.orderConfirmed", "/customer/order?id=" + orderId,
                    order.getShopName(), order.getPickupCode());
            notifier.send(sellerIdOf(order), "notify.newOrder", "/seller/orders",
                    orderId, order.getItemCount());
            return order;
        });
    }

    /** Free cancellation until the pickup window starts. Stock goes back; simulated payments are refunded. */
    public void cancel(long customerId, long orderId) {
        Order order = ownOrder(customerId, orderId);
        Instant now = clock.instant();
        if (!order.isCancellableAt(now)) {
            throw new BusinessException(switch (order.getStatus()) {
                case CONFIRMED -> "error.cancelTooLate";
                case CANCELLED -> "error.orderAlreadyCancelled";
                default -> "error.orderNotCancellable";
            });
        }
        boolean wasConfirmed = order.getStatus() == OrderStatus.CONFIRMED;
        // Conditional status update: a double submit, a second tab or the hold scheduler cannot release stock twice.
        if (!releaseHold(order, OrderStatus.CANCELLED)) {
            throw new BusinessException("error.orderChanged");
        }
        if (wasConfirmed) {
            notifier.send(sellerIdOf(order), "notify.orderCancelled", "/seller/orders", orderId);
            notifier.send(customerId,
                    order.getPaymentStatus() == PaymentStatus.REFUNDED ? "notify.orderCancelledRefunded" : "notify.orderCancelledByYou",
                    "/customer/order?id=" + orderId, orderId, order.getShopName());
        }
    }

    /**
     * Admin cancels an open order (held or confirmed), e.g. a mistaken or test order, even after pickup has started.
     * Stock goes back, an online payment is refunded, and both the shop and the customer are told why.
     */
    public Order cancelByAdmin(long orderId, String reason) {
        Order order = orders.findById(orderId).orElseThrow(NotFoundException::new);
        if (order.getStatus() != OrderStatus.HELD && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BusinessException("error.orderNotCancellable");
        }
        boolean wasConfirmed = order.getStatus() == OrderStatus.CONFIRMED;
        if (!releaseHold(order, OrderStatus.CANCELLED)) {
            throw new BusinessException("error.orderChanged");
        }
        if (wasConfirmed) {
            notifier.send(sellerIdOf(order), "notify.orderCancelledByAdmin", "/seller/orders", orderId, reason);
        }
        notifier.send(order.getCustomerId(), "notify.orderCancelledByAdminCustomer", "/customer/order?id=" + orderId,
                orderId, order.getShopName(), reason);
        return order;
    }

    /**
     * Moves an open order to a closed state and returns its stock, in one transaction.
     * Uses a conditional status update, so the scheduler and the customer cannot both release it.
     */
    private boolean releaseHold(Order order, OrderStatus target) {
        OrderStatus previous = order.getStatus();
        return tx.inTransaction(() -> {
            order.changeStatus(target);
            if (previous == OrderStatus.CONFIRMED && order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUNDED);
            }
            // A cancelled Cash on Pickup order no longer has anything due at the shop.
            if (target == OrderStatus.CANCELLED && order.getPaymentStatus() == PaymentStatus.DUE_AT_PICKUP) {
                order.setPaymentStatus(PaymentStatus.UNPAID);
            }
            if (!orders.updateState(order, previous)) {
                return false;
            }
            order.getItems().forEach(stock::release);
            return true;
        });
    }

    /** Scheduler job: releases every reservation hold whose 15 minutes are over. */
    public int releaseExpiredHolds() {
        int released = 0;
        for (Order order : orders.findExpiredHolds(clock.instant())) {
            try {
                if (releaseHold(order, OrderStatus.EXPIRED)) {
                    released++;
                    notifier.send(order.getCustomerId(), "notify.holdExpired", "/cart", order.getShopName());
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not release hold " + order.getId(), e);
            }
        }
        return released;
    }

    /** How long before the end of the pickup window a customer with an uncollected order is reminded. */
    static final java.time.Duration PICKUP_REMINDER = java.time.Duration.ofMinutes(60);

    /**
     * Background job: reminds each customer once, about an hour before the pickup window ends (time to travel), that a confirmed
     * order is still waiting (in-app and, when they turned it on, on their phone). Orders confirmed inside that last
     * hour are skipped: the customer has just ordered and knows. Returns the number of reminders sent.
     */
    public int sendPickupReminders() {
        Instant now = clock.instant();
        int sent = 0;
        for (Order order : orders.findPickupsEndingSoon(now, now.plus(PICKUP_REMINDER))) {
            try {
                if (orders.markPickupReminded(order.getId(), now) && needsReminder(order)) {
                    notifier.send(order.getCustomerId(), "notify.pickupReminder", "/customer/order?id=" + order.getId(),
                            order.getShopName(), TimeUtil.formatTime(order.getPickupWindow().getEnd()));
                    sent++;
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not send the pickup reminder for order " + order.getId(), e);
            }
        }
        return sent;
    }

    /** A collected order is asked for a rating this long after pickup. */
    static final java.time.Duration REVIEW_PROMPT_AFTER = java.time.Duration.ofHours(3);
    /** Orders collected longer ago than this are not prompted any more (e.g. after a long outage). */
    static final java.time.Duration REVIEW_PROMPT_UNTIL = java.time.Duration.ofDays(2);

    /**
     * Asks customers to rate an order a few hours after they collected it: once per order, only when not rated
     * yet, and never at night (22:00 to 09:00 Bangladesh time) so nobody is woken by a phone notification.
     */
    public int sendReviewPrompts() {
        Instant now = clock.instant();
        if (!promptHours(now)) {
            return 0;
        }
        int sent = 0;
        for (Order order : orders.findUnratedCompleted(now.minus(REVIEW_PROMPT_UNTIL), now.minus(REVIEW_PROMPT_AFTER))) {
            try {
                if (orders.markReviewPrompted(order.getId(), now)) {
                    notifier.send(order.getCustomerId(), "notify.reviewPrompt", "/customer/order?id=" + order.getId() + "#rev-h",
                            order.getShopName());
                    sent++;
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Could not send the rating prompt for order " + order.getId(), e);
            }
        }
        return sent;
    }

    /** Daytime in Bangladesh: 09:00 up to 22:00. */
    static boolean promptHours(Instant now) {
        int hour = now.atZone(com.sheshbazar.util.TimeUtil.DHAKA).getHour();
        return hour >= 9 && hour < 22;
    }

    /** False for an order confirmed in the final half hour of its pickup window (or never confirmed). */
    static boolean needsReminder(Order order) {
        Instant confirmed = order.getConfirmedAt();
        return confirmed != null && confirmed.isBefore(order.getPickupWindow().getEnd().minus(PICKUP_REMINDER));
    }

    public List<Order> ordersForCustomer(long customerId) {
        return orders.findByCustomer(customerId);
    }

    public Order ownOrder(long customerId, long orderId) {
        return orders.findById(orderId).filter(o -> o.getCustomerId() == customerId).orElseThrow(NotFoundException::new);
    }

    public SavingsSummary savings(long customerId) {
        return orders.savingsForCustomer(customerId);
    }

    public List<PaymentMethod> paymentOptions(long customerId) {
        return PaymentMethodFactory.availableFor(customer(customerId));
    }

    public Customer customer(long customerId) {
        return users.findById(customerId).filter(Customer.class::isInstance).map(Customer.class::cast)
                .orElseThrow(NotFoundException::new);
    }

    // ------------------------------------------------------------------ seller side

    public List<Order> ordersForSeller(long sellerId, OrderStatus statusOrNull) {
        return orders.findByShop(shopService.shopOf(sellerId).getId(), statusOrNull);
    }

    /** The seller types the customer's 6-digit code to complete the pickup. */
    public Order confirmPickup(long sellerId, String code) {
        String clean = code == null ? "" : code.replaceAll("\\s", "");
        if (!clean.matches("\\d{6}")) {
            throw new BusinessException("error.codeFormat");
        }
        long shopId = shopService.shopOf(sellerId).getId();
        Order order = orders.findConfirmedByShopAndCode(shopId, clean)
                .filter(o -> o.matchesPickupCode(clean))
                .orElseThrow(() -> new BusinessException("error.codeUnknown"));
        Instant now = clock.instant();
        tx.run(() -> {
            order.changeStatus(OrderStatus.COMPLETED);
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setCompletedAt(now);
            if (!orders.updateState(order, OrderStatus.CONFIRMED)) {
                throw new BusinessException("error.orderChanged");
            }
            // The platform earns its commission when the food is handed over; the rate is fixed on the order.
            // A commission-free month earned by inviting a shop charges 0%.
            boolean free = referrals != null && referrals.commissionFree(shopId, now);
            CommissionPolicy commission = new CommissionPolicy(free ? java.math.BigDecimal.ZERO : settings.commissionPercent());
            orders.recordCommission(order.getId(), commission.getPercent(), commission.commissionOn(order.getTotal()));
            notifier.send(order.getCustomerId(), "notify.pickupDone", "/customer/account",
                    order.getShopName(), order.getSavings());
        });
        if (referrals != null) {
            referrals.afterPickup(sellerId);
        }
        return order;
    }

    /** After the pickup window ends without a pickup, the seller records a no-show (stock returns to the batch). */
    public void markNoShow(long sellerId, long orderId) {
        long shopId = shopService.shopOf(sellerId).getId();
        Order order = orders.findById(orderId).filter(o -> o.getShopId() == shopId).orElseThrow(NotFoundException::new);
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new BusinessException("error.invalidTransition", order.getStatus().name(), OrderStatus.NO_SHOW.name());
        }
        if (!order.getPickupWindow().hasEnded(clock.instant())) {
            throw new BusinessException("error.noShowTooEarly");
        }
        tx.run(() -> {
            if (!releaseHold(order, OrderStatus.NO_SHOW)) {
                throw new BusinessException("error.orderChanged");
            }
            Customer customer = customer(order.getCustomerId());
            boolean revoked = new NoShowPolicy(settings.noShowLimit()).recordNoShow(customer);
            users.updateCustomerNoShow(customer);
            notifier.send(customer.getId(), revoked ? "notify.codRevoked" : "notify.noShow", "/customer/orders",
                    order.getShopName(), customer.getNoShowCount());
        });
    }

    private long sellerIdOf(Order order) {
        return shopService.shopById(order.getShopId()).getSellerId();
    }
}
