package com.sheshbazar.service;

import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.SingleItemListing;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The home page's "Expiring soon" window: 6 hours, widened hour by hour when nothing ends that soon. */
class ExpiringWindowTest {
    private static final Instant NOW = Instant.parse("2026-12-04T06:00:00Z");

    private static Listing endingIn(Duration d) {
        SingleItemListing l = new SingleItemListing();
        l.setExpiryWindow(new ExpiryWindow(NOW.minus(Duration.ofHours(1)), NOW.plus(d)));
        l.setPickupWindow(new PickupWindow(NOW.minus(Duration.ofHours(1)), NOW.plus(d)));
        return l;
    }

    private static int hours(Duration... ends) {
        return MarketplaceService.expiringWindowHours(
                java.util.Arrays.stream(ends).map(ExpiringWindowTest::endingIn).toList(), NOW);
    }

    @Test
    void sixHoursWhenSomethingEndsThatSoon() {
        assertEquals(6, hours(Duration.ofHours(2), Duration.ofHours(30)));
        assertEquals(6, hours(Duration.ofHours(6)));
    }

    @Test
    void widensToTheNextWholeHourOfTheDealsShown() {
        assertEquals(7, hours(Duration.ofMinutes(6 * 60 + 20)));
        assertEquals(11, hours(Duration.ofMinutes(10 * 60 + 27), Duration.ofMinutes(10 * 60 + 27)));
        assertEquals(9, hours(Duration.ofHours(8), Duration.ofHours(9)));
        // Only the next four deals to end decide the window.
        assertEquals(10, hours(Duration.ofHours(7), Duration.ofHours(8), Duration.ofHours(9), Duration.ofHours(10),
                Duration.ofHours(40)));
    }

    @Test
    void neverMoreThanFortyEightHours() {
        assertEquals(48, hours(Duration.ofHours(20), Duration.ofMinutes(47 * 60 + 30), Duration.ofHours(60)));
        assertEquals(0, hours(Duration.ofHours(49)));
        assertEquals(0, MarketplaceService.expiringWindowHours(List.of(), NOW));
    }

    @Test
    void mapHasOnePinPerShopWithItsDealCountAndLowestPrice() {
        com.sheshbazar.model.Shop a = new com.sheshbazar.model.Shop();
        a.setId(1);
        a.setName("Ruchi Kitchen");
        a.setLocation(new com.sheshbazar.model.GeoPoint(23.73, 90.39));
        com.sheshbazar.model.Shop b = new com.sheshbazar.model.Shop();
        b.setId(2);
        b.setName("No location");
        java.util.List<Listing> deals = new java.util.ArrayList<>();
        for (String price : new String[] {"90", "40", "200"}) {
            SingleItemListing l = new SingleItemListing();
            l.setShop(a);
            l.setOriginalPrice(com.sheshbazar.model.Money.of(price));
            l.setFloorPrice(com.sheshbazar.model.Money.of("1"));
            deals.add(l);
        }
        SingleItemListing other = new SingleItemListing();
        other.setShop(b);
        deals.add(other);

        var pins = MarketplaceService.mapPins(deals);
        assertEquals(1, pins.size(), "a shop without a location gets no pin");
        assertEquals(3, pins.get(0).deals());
        assertEquals(com.sheshbazar.model.Money.of("40"), pins.get(0).fromPrice());
        assertEquals(23.73, pins.get(0).lat());
    }
}
