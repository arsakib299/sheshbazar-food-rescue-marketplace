package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeoTest {
    private static final GeoPoint TSC = new GeoPoint(23.7320, 90.3957);
    private static final GeoPoint NEW_MARKET = new GeoPoint(23.7335, 90.3846);
    private static final GeoPoint GULSHAN_1 = new GeoPoint(23.7806, 90.4163);

    @Test
    void haversineMatchesKnownDistances() {
        assertEquals(0.0, TSC.distanceKm(TSC), 1e-9);
        assertEquals(1.14, TSC.distanceKm(NEW_MARKET), 0.05);
        assertEquals(5.79, TSC.distanceKm(GULSHAN_1), 0.1);
        // Dhaka to Chattogram is roughly 216 km in a straight line.
        assertEquals(216, new GeoPoint(23.8103, 90.4125).distanceKm(new GeoPoint(22.3569, 91.7832)), 5);
    }

    @Test
    void haversineIsSymmetric() {
        assertEquals(TSC.distanceKm(GULSHAN_1), GULSHAN_1.distanceKm(TSC), 1e-9);
    }

    @Test
    void boundingBoxContainsEveryPointInsideTheRadius() {
        Random random = new Random(42);
        for (int radius : new int[]{1, 3, 5, 10}) {
            GeoPoint.BoundingBox box = TSC.boundingBox(radius);
            for (int i = 0; i < 2000; i++) {
                GeoPoint p = new GeoPoint(TSC.getLat() + (random.nextDouble() - 0.5) * 0.4,
                        TSC.getLon() + (random.nextDouble() - 0.5) * 0.4);
                if (TSC.distanceKm(p) <= radius) {
                    assertTrue(box.contains(p), "pre-filter must not drop a point inside the circle");
                }
            }
        }
    }

    @Test
    void boundingBoxExcludesFarPoints() {
        GeoPoint.BoundingBox box = TSC.boundingBox(1);
        assertTrue(box.contains(NEW_MARKET) || TSC.distanceKm(NEW_MARKET) > 1);
        assertFalse(box.contains(GULSHAN_1));
        assertTrue(TSC.boundingBox(10).contains(GULSHAN_1));
    }

    @Test
    void radiusMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> TSC.boundingBox(0));
    }

    @Test
    void searchCriteriaDropsRadiusWithoutOriginAndRejectsOddValues() {
        SearchCriteria noOrigin = new SearchCriteria(null, null, null, 5, SortOption.NEAREST, null, null, 20);
        assertEquals(null, noOrigin.radiusKm());
        assertEquals(SortOption.EXPIRING, noOrigin.sort());
        SearchCriteria odd = new SearchCriteria(null, null, null, 7, null, TSC, null, 20);
        assertEquals(null, odd.radiusKm());
        assertEquals(SortOption.NEAREST, odd.sort());
    }
}
