package com.sheshbazar.util;

import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Shop;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuredDataTest {

    @Test
    void shopNamesCannotBreakOutOfTheScript() {
        Shop s = new Shop();
        s.setId(3);
        s.setName("Evil </script><script>alert(1)</script> \"Bakery\"");
        s.setAddress("Road 1");
        s.setLocation(new GeoPoint(23.7, 90.4));
        String json = StructuredData.store(s, "https://x/shop?id=3", null);
        assertFalse(json.contains("<"), json);
        assertTrue(json.contains("\\u003c/script\\u003e"), json);
        assertTrue(json.contains("\\\"Bakery\\\""));
        assertTrue(json.contains("\"latitude\":23.7"));
        assertFalse(json.contains("aggregateRating"), "no rating without reviews");
    }
}
