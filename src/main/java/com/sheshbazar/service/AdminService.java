package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.AuditEntry;
import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderStatus;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.SavingsSummary;
import com.sheshbazar.model.SellerStatus;
import com.sheshbazar.model.User;
import com.sheshbazar.repository.AuditLogRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.OrderRepository;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.util.List;

/** Admin-only reads and account actions: platform metrics, customers, listings, orders and the audit log. */
public class AdminService {
    private final UserRepository users;
    private final ListingRepository listings;
    private final OrderRepository orders;
    private final AuditLogRepository audit;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;
    private final OrderService orderService;

    public AdminService(UserRepository users, ListingRepository listings, OrderRepository orders,
                        AuditLogRepository audit, Notifier notifier, TransactionManager tx, Clock clock,
                        OrderService orderService) {
        this.orderService = orderService;
        this.users = users;
        this.listings = listings;
        this.orders = orders;
        this.audit = audit;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    public Metrics metrics() {
        long customers = users.countByRole(Role.CUSTOMER);
        long sellers = users.countByRole(Role.SELLER);
        long admins = users.countByRole(Role.ADMIN);
        return new Metrics(customers + sellers + admins, customers, sellers,
                users.countSellersByStatus(SellerStatus.VERIFIED), users.countSellersByStatus(SellerStatus.PENDING),
                listings.countActive(clock.instant()), orders.countAll(), orders.platformSavings(),
                listings.findModerationQueue().size());
    }

    public List<Customer> customers() {
        return users.findCustomers();
    }

    /** Gives Cash on Pickup back to a customer who lost it through the no-show policy. */
    /** Cancels an open order with a reason (required), recorded in the audit log. */
    public void cancelOrder(long adminId, long orderId, String reason) {
        String note = reason == null ? "" : reason.trim();
        if (note.isEmpty()) {
            throw ValidationException.of("reason", "validation.reasonRequired");
        }
        if (note.length() > 300) {
            throw ValidationException.of("reason", "validation.tooLong");
        }
        orderService.cancelByAdmin(orderId, note);
        audit.insert(adminId, "ORDER_CANCEL", "ORDER", orderId, note, clock.instant());
    }

    public void resetNoShows(long adminId, long customerId, String reason) {
        tx.run(() -> {
            Customer c = users.findById(customerId).filter(Customer.class::isInstance).map(Customer.class::cast)
                    .orElseThrow(NotFoundException::new);
            c.resetNoShows();
            users.updateCustomerNoShow(c);
            audit.insert(adminId, "CUSTOMER_RESET_NO_SHOW", "CUSTOMER", customerId, blankToNull(reason), clock.instant());
            notifier.send(customerId, "notify.codRestored", "/customer/account");
        });
    }

    /**
     * Sends a test notification to the account with this e-mail or mobile number: in-app, and on every phone or
     * browser where that account turned notifications on. Lets the admin check that push works end to end.
     */
    public User sendTestNotification(long adminId, String login) {
        String l = login == null ? "" : login.trim();
        if (l.isEmpty()) {
            throw ValidationException.of("login", "validation.required");
        }
        User u = users.findByLogin(l).orElseThrow(() -> new BusinessException("adminPush.notFound"));
        notifier.send(u.getId(), "notify.test", u.getHomePath());
        audit.insert(adminId, "PUSH_TEST", "USER", u.getId(), null, clock.instant());
        return u;
    }

    public void setActive(long adminId, long userId, boolean active, String reason) {
        if (adminId == userId) {
            throw new BusinessException("error.selfDisable");
        }
        tx.run(() -> {
            User u = users.findById(userId).orElseThrow(NotFoundException::new);
            if (u.getRole() == Role.ADMIN) {
                throw new BusinessException("error.selfDisable");
            }
            users.setActive(userId, active);
            audit.insert(adminId, active ? "USER_ENABLE" : "USER_DISABLE", u.getRole().name(), userId,
                    blankToNull(reason), clock.instant());
        });
    }

    public List<Listing> listings(ListingStatus statusOrNull) {
        return listings.findAllForAdmin(statusOrNull);
    }

    public List<Order> orders(OrderStatus statusOrNull) {
        return orders.findAllForAdmin(statusOrNull);
    }

    public List<AuditEntry> audit() {
        return audit.findRecent(200);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Dashboard numbers. Items rescued and savings count completed pickups only. */
    public record Metrics(long totalUsers, long customers, long sellers, long verifiedSellers, long pendingSellers,
                          long activeListings, long orders, SavingsSummary rescued, int moderationQueue) {
        public long getTotalUsers() {
            return totalUsers;
        }

        public long getCustomers() {
            return customers;
        }

        public long getSellers() {
            return sellers;
        }

        public long getVerifiedSellers() {
            return verifiedSellers;
        }

        public long getPendingSellers() {
            return pendingSellers;
        }

        public long getActiveListings() {
            return activeListings;
        }

        public long getOrders() {
            return orders;
        }

        public SavingsSummary getRescued() {
            return rescued;
        }

        public int getModerationQueue() {
            return moderationQueue;
        }
    }
}
