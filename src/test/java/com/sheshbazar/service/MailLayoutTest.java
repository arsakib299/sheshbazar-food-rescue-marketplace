package com.sheshbazar.service;

import com.sheshbazar.model.GeoPoint;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MailLayoutTest {

    @Test
    void everyValueIsEscaped() {
        String bad = "<script>\"x\"</script>";
        String html = MailLayout.open(bad) + MailLayout.p(bad) + MailLayout.row(bad, bad) + MailLayout.code(bad, bad)
                + MailLayout.button(bad, bad, true) + MailLayout.map("https://x.test", 5, bad) + MailLayout.small(bad);
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("https://x.test/map/shop?id=5"));
    }

    @Test
    void datesAreWrittenInTheReadersLanguage() {
        Instant at = Instant.parse("2026-12-13T13:19:00Z");
        assertEquals("Sunday, 13 December, 7:19 PM", MailLayout.when(at, Locale.ENGLISH));
        assertTrue(MailLayout.when(at, Locale.forLanguageTag("bn")).contains("১৩ ডিসেম্বর, ৭:১৯ PM"));
    }

    @Test
    void siteAddressComesFromTheLink() {
        assertEquals("https://x.test", MailLayout.siteOf("https://x.test/donation?t=1", "/donation?"));
        assertNull(MailLayout.siteOf("u", "/customer/order"));
    }

    @Test
    void mapPositionFollowsWebMercator() {
        double[] zero = ShopMapService.pixel(new GeoPoint(0, 0));
        assertEquals(256 * 65536 / 2.0, zero[0], 0.01);
        assertEquals(256 * 65536 / 2.0, zero[1], 0.01);
        assertTrue(ShopMapService.pixel(new GeoPoint(23.8, 90.4))[1] < zero[1], "north is up");
    }
}
