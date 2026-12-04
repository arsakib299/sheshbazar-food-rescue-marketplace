package com.sheshbazar.service;

import com.sheshbazar.model.Batch;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.RescueBoxListing;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.model.DiscountType;
import com.sheshbazar.strategy.FixedAmountDiscount;
import com.sheshbazar.strategy.PercentageDiscount;
import com.sheshbazar.util.TimeUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoRestockServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-04T06:00:00Z");

    private static SingleItemListing single(long id, long productId, ListingStatus status, Instant created,
                                            Duration batchLife, int initialQty) {
        Batch b = new Batch();
        b.setCreatedAt(created);
        b.setExpiryAt(created.plus(batchLife));
        b.setInitialQuantity(initialQty);
        SingleItemListing l = new SingleItemListing();
        l.setId(id);
        l.setProductId(productId);
        l.setStatus(status);
        l.setCreatedAt(created);
        l.setBatch(b);
        return l;
    }

    private static RescueBoxListing box(long id, String title, ListingStatus status, Instant created, Duration window) {
        RescueBoxListing l = new RescueBoxListing();
        l.setId(id);
        l.setTitle(title);
        l.setDescription("Assorted items");
        l.setCategory(ProductCategory.values()[0]);
        l.setFoodType(FoodType.BAKERY);
        l.setFloorPrice(Money.of("150.00"));
        l.setOriginalPrice(Money.of("400.00"));
        l.setBoxTotal(5);
        l.setStatus(status);
        l.setCreatedAt(created);
        l.setExpiryWindow(new ExpiryWindow(created, created.plus(window)));
        l.setPickupWindow(new PickupWindow(created, created.plus(window)));
        return l;
    }

    private static final Instant WEEK_AGO = NOW.minus(Duration.ofDays(7));

    @Test
    void endedProductWithoutOpenListingIsListedAgain() {
        List<DemoRestockService.Plan> plans = DemoRestockService.plan(
                List.of(single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 12)), NOW);

        assertEquals(1, plans.size());
        DemoRestockService.SinglePlan p = assertInstanceOf(DemoRestockService.SinglePlan.class, plans.get(0));
        assertEquals(10, p.templateId());
        assertEquals(1, p.productId());
        Map<String, String> f = p.form();
        assertEquals("12", f.get("quantity"));
        assertTrue(f.get("batchNumber").startsWith("DEMO-"));
        assertEquals(TimeUtil.toLocalInput(NOW.plus(Duration.ofHours(30))), f.get("expiryAt"));
        assertEquals(TimeUtil.toLocalInput(NOW), f.get("pickupStart"));
        assertEquals(f.get("expiryAt"), f.get("pickupEnd"), "pickup runs until expiry, never after it");
    }

    @Test
    void theEndedDealsDiscountIsCarriedOver() {
        SingleItemListing pct = single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5);
        pct.applyDiscount(new PercentageDiscount(35));
        SingleItemListing fixed = single(11, 2, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5);
        fixed.applyDiscount(new FixedAmountDiscount(Money.of("20.00")));
        SingleItemListing none = single(12, 3, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5);

        Map<Long, DemoRestockService.SinglePlan> byTemplate = new java.util.HashMap<>();
        for (DemoRestockService.Plan p : DemoRestockService.plan(List.of(pct, fixed, none), NOW)) {
            byTemplate.put(p.templateId(), (DemoRestockService.SinglePlan) p);
        }
        assertEquals(DiscountType.PERCENT, byTemplate.get(10L).discountType());
        assertEquals(0, new BigDecimal("35").compareTo(byTemplate.get(10L).discountValue()));
        assertEquals(DiscountType.FIXED, byTemplate.get(11L).discountType());
        assertEquals(0, new BigDecimal("20").compareTo(byTemplate.get(11L).discountValue()));
        assertEquals(DiscountType.NONE, byTemplate.get(12L).discountType());
    }

    @Test
    void anEarlierDiscountIsUsedWhenTheLastRestockHadNone() {
        SingleItemListing original = single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5);
        original.applyDiscount(new PercentageDiscount(40));
        SingleItemListing restockWithout = single(20, 1, ListingStatus.EXPIRED, WEEK_AGO.plus(Duration.ofDays(3)),
                Duration.ofHours(30), 5);

        DemoRestockService.SinglePlan p = (DemoRestockService.SinglePlan) DemoRestockService.plan(
                List.of(original, restockWithout), NOW).get(0);
        assertEquals(20, p.templateId(), "the newest ended deal is still the template");
        assertEquals(DiscountType.PERCENT, p.discountType());
        assertEquals(0, new BigDecimal("40").compareTo(p.discountValue()));
    }

    @Test
    void eachProductWaitsItsOwnPauseAfterItsDealEnds() {
        Duration delay = DemoRestockService.restockDelay("p1");
        assertTrue(!delay.isNegative() && delay.compareTo(DemoRestockService.MAX_RESTOCK_DELAY) <= 0);
        SingleItemListing ended = single(10, 1, ListingStatus.EXPIRED, NOW.minus(Duration.ofHours(30)),
                Duration.ofHours(30), 5);
        Instant endedAt = NOW.minus(Duration.ofHours(1));
        ended.setExpiryWindow(new ExpiryWindow(endedAt.minus(Duration.ofHours(10)), endedAt));
        ended.setPickupWindow(new PickupWindow(endedAt.minus(Duration.ofHours(10)), endedAt));

        Instant due = endedAt.plus(delay);
        if (delay.compareTo(Duration.ofMinutes(1)) >= 0) {
            assertTrue(DemoRestockService.plan(List.of(ended), due.minus(Duration.ofMinutes(1))).isEmpty(), "too early");
        }
        assertEquals(1, DemoRestockService.plan(List.of(ended), due).size(), "listed again once the pause is over");

        java.util.Set<Duration> delays = new java.util.HashSet<>();
        for (int p = 1; p <= 40; p++) {
            delays.add(DemoRestockService.restockDelay("p" + p));
        }
        assertTrue(delays.size() > 20, "products get different pauses: " + delays.size());
    }

    @Test
    void openOrPausedListingMeansNoRestock() {
        Listing expired = single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5);
        assertTrue(DemoRestockService.plan(
                List.of(expired, single(11, 1, ListingStatus.ACTIVE, NOW, Duration.ofHours(30), 5)), NOW).isEmpty());
        assertTrue(DemoRestockService.plan(
                List.of(expired, single(12, 1, ListingStatus.PAUSED, NOW, Duration.ofHours(30), 5)), NOW).isEmpty());
    }

    @Test
    void removedListingsAreNeverUsedAsTemplates() {
        assertTrue(DemoRestockService.plan(
                List.of(single(10, 1, ListingStatus.REMOVED, WEEK_AGO, Duration.ofHours(30), 5)), NOW).isEmpty());
    }

    @Test
    void newestEndedListingOfAProductIsTheTemplate() {
        List<DemoRestockService.Plan> plans = DemoRestockService.plan(List.of(
                single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(30), 5),
                single(20, 1, ListingStatus.EXPIRED, WEEK_AGO.plus(Duration.ofDays(2)), Duration.ofHours(30), 8),
                single(15, 1, ListingStatus.EXPIRED, WEEK_AGO.plus(Duration.ofDays(1)), Duration.ofHours(30), 6)), NOW);

        assertEquals(1, plans.size(), "one restock per product");
        assertEquals(20, plans.get(0).templateId());
        assertEquals("8", plans.get(0).form().get("quantity"));
    }

    @Test
    void lifetimeIsKeptBetweenOneDayAndOneWeek() {
        assertEquals(Duration.ofHours(24), DemoRestockService.lifetime(NOW, NOW.plus(Duration.ofHours(3))));
        assertEquals(Duration.ofHours(48), DemoRestockService.lifetime(NOW, NOW.plus(Duration.ofHours(48))));
        assertEquals(Duration.ofDays(7), DemoRestockService.lifetime(NOW, NOW.plus(Duration.ofHours(243))));
        assertEquals(Duration.ofHours(24), DemoRestockService.lifetime(null, NOW));
    }

    @Test
    void endedRescueBoxIsCreatedAgainWithTheSameTerms() {
        List<DemoRestockService.Plan> plans = DemoRestockService.plan(
                List.of(box(30, "Evening Bread Box", ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(6))), NOW);

        assertEquals(1, plans.size());
        DemoRestockService.BoxPlan p = assertInstanceOf(DemoRestockService.BoxPlan.class, plans.get(0));
        Map<String, String> f = p.form();
        assertEquals("Evening Bread Box", f.get("title"));
        assertEquals("150.00", f.get("boxPrice"));
        assertEquals("400.00", f.get("minValue"));
        assertEquals("5", f.get("count"));
        assertEquals("BAKERY", f.get("foodType"));
        assertEquals(TimeUtil.toLocalInput(NOW.plus(Duration.ofHours(24))), f.get("pickupEnd"));
    }

    @Test
    void openBoxWithTheSameTitleMeansNoNewBox() {
        assertTrue(DemoRestockService.plan(List.of(
                box(30, "Evening Bread Box", ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(6)),
                box(31, "evening bread box ", ListingStatus.ACTIVE, NOW, Duration.ofHours(6))), NOW).isEmpty());
    }

    @Test
    void plannedPickupWindowsPassTheRealSellerValidation() {
        ListingService validator = new ListingService(null, null, null, null, null, null, null, null);
        List<DemoRestockService.Plan> plans = DemoRestockService.plan(List.of(
                single(10, 1, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(3), 5),
                single(11, 2, ListingStatus.EXPIRED, WEEK_AGO, Duration.ofDays(20), 5),
                box(30, "Box", ListingStatus.EXPIRED, WEEK_AGO, Duration.ofHours(6))), NOW);

        assertEquals(3, plans.size());
        for (DemoRestockService.Plan p : plans) {
            Map<String, String> f = p.form();
            Instant latestEnd = f.containsKey("expiryAt") ? TimeUtil.parseLocalInput(f.get("expiryAt")).orElseThrow() : null;
            assertDoesNotThrow(() -> validator.parsePickupWindow(f, NOW, latestEnd), "template " + p.templateId());
        }
    }
}
