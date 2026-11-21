package com.sheshbazar.model;

import com.sheshbazar.util.Json;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZoneTest {
    private static final Zone DIU = new Zone(9, "Daffodil International University", "ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি",
            ZoneType.CAMPUS, "Dhaka", "Daffodil Smart City, Birulia, Savar", new GeoPoint(23.879092, 90.321482), true);

    @Test
    void diuIsFoundByNameAcronymLocalityAndBangla() {
        assertEquals("DIU", DIU.getAcronym());
        assertTrue(DIU.matches("diu"));
        assertTrue(DIU.matches("Daffodil"));
        assertTrue(DIU.matches("birulia"));
        assertTrue(DIU.matches("Savar"));
        assertTrue(DIU.matches("ড্যাফোডিল"));
        assertFalse(DIU.matches("dhanmondi"));
        assertFalse(DIU.matches("  "));
    }

    @Test
    void displayNameFollowsLanguage() {
        assertEquals("Daffodil International University", DIU.displayName("en"));
        assertEquals("ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি", DIU.displayName("bn"));
        assertTrue(DIU.isPopular());
    }

    @Test
    void diuIsAbout18KmFromDhakaUniversityInStraightLine() {
        double km = DIU.getCenter().distanceKm(new GeoPoint(23.7320, 90.3957));
        assertTrue(km > 17 && km < 19, "straight-line distance was " + km);
    }

    @Test
    void jsonStringsAreEscaped() {
        assertEquals("\"a\\\"b\\\\c\\n\"", Json.str("a\"b\\c\n"));
        assertEquals("\"\\u003cscript\\u003e\"", Json.str("<script>"));
        assertEquals("null", Json.str(null));
        assertEquals("\"বাংলা\"", Json.str("বাংলা"));
        assertEquals("23.879092", Json.num(23.8790923));
    }
}
