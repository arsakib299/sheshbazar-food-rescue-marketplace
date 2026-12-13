package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.SavingsSummary;
import com.sheshbazar.repository.JdbcSupport;
import com.sheshbazar.repository.OrderRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The public "our impact" numbers: food items rescued, money customers saved, shops on board and an estimate of the
 * greenhouse gas avoided. Counted from completed pickups and collected donations only, cached for ten minutes (the landing and home pages
 * show them on every visit). Hidden until there is something worth showing.
 */
public class ImpactService {
    private static final Logger LOG = Logger.getLogger(ImpactService.class.getName());
    /** About 2.5 kg CO2e is avoided per meal not wasted (the figure food-waste apps commonly use). */
    static final double KG_CO2E_PER_ITEM = 2.5;
    static final long SHOW_FROM_ITEMS = 10;
    private static final Duration CACHE = Duration.ofMinutes(10);

    private final OrderRepository orders;
    private final ShopCounter shops;
    private final LongSupplier donatedItems;
    private final Clock clock;
    private volatile Impact cached;
    private volatile Instant cachedAt = Instant.EPOCH;

    public ImpactService(OrderRepository orders, ShopCounter shops, LongSupplier donatedItems, Clock clock) {
        this.orders = orders;
        this.shops = shops;
        this.donatedItems = donatedItems;
        this.clock = clock;
    }

    /** Current numbers, or null when they cannot be read or are still too small to show. */
    public Impact impact() {
        Instant now = clock.instant();
        if (cached == null || now.isAfter(cachedAt.plus(CACHE))) {
            try {
                cached = of(orders.platformSavings(), shops.verifiedShops(), donatedItems.getAsLong(), shops.nonFoodItems());
                cachedAt = now;
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Impact numbers could not be read", e);
                return null;
            }
        }
        return cached.show() ? cached : null;
    }

    static Impact of(SavingsSummary s, long shopCount, long donated, long nonFood) {
        long items = s.getItemsRescued() + donated;
        return new Impact(items, s.getSavings(), shopCount, Math.round(Math.max(0, items - nonFood) * KG_CO2E_PER_ITEM), donated);
    }

    public record Impact(long items, Money saved, long shops, long kgCo2e, long donated) {
        public boolean show() {
            return items >= SHOW_FROM_ITEMS;
        }

        public long getItems() {
            return items;
        }

        public Money getSaved() {
            return saved;
        }

        public long getShops() {
            return shops;
        }

        /** How many of the items went to partner organisations for free. */
        public long getDonated() {
            return donated;
        }

        public long getKgCo2e() {
            return kgCo2e;
        }
    }

    /** Number of approved shops. */
    public interface ShopCounter {
        long verifiedShops();

        /** Collected items that are not food: the greenhouse gas estimate is for food only. */
        long nonFoodItems();
    }

    public static class JdbcShopCounter extends JdbcSupport implements ShopCounter {
        public JdbcShopCounter(TransactionManager tx) {
            super(tx);
        }

        @Override
        public long nonFoodItems() {
            return queryLong("""
                    SELECT (SELECT COALESCE(SUM(i.quantity), 0) FROM order_items i JOIN orders o ON o.id = i.order_id
                            JOIN listings l ON l.id = i.listing_id WHERE o.status = 'COMPLETED' AND l.food_type = 'NON_FOOD')
                         + (SELECT COALESCE(SUM(d.quantity), 0) FROM donations d JOIN listings l ON l.id = d.listing_id
                            WHERE d.status = 'COLLECTED' AND l.food_type = 'NON_FOOD')""");
        }

        @Override
        public long verifiedShops() {
            return queryLong("""
                    SELECT COUNT(*) FROM shops s JOIN sellers se ON se.user_id = s.seller_id
                    JOIN users u ON u.id = s.seller_id WHERE se.status = 'VERIFIED' AND u.active = TRUE""");
        }
    }
}
