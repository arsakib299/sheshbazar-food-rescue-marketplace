package com.sheshbazar.service;

import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Zone;
import com.sheshbazar.model.ZoneType;
import com.sheshbazar.repository.ZoneRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Live location suggestions come from local pickup zones only and never reach the external geocoder. */
class GeoSuggestTest {
    private static final List<Zone> ZONES = List.of(
            new Zone(9, "Daffodil International University", "ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি", ZoneType.CAMPUS,
                    "Dhaka", "Daffodil Smart City, Birulia, Savar", new GeoPoint(23.879092, 90.321482), true),
            new Zone(4, "Dhanmondi 27", null, ZoneType.NEIGHBOURHOOD, "Dhaka", null, new GeoPoint(23.7561, 90.374), false));

    private static final ZoneRepository REPO = new ZoneRepository() {
        @Override
        public List<Zone> findAll() {
            return ZONES;
        }

        @Override
        public Optional<Zone> findById(long id) {
            return ZONES.stream().filter(z -> z.getId() == id).findFirst();
        }
    };

    /** The geocoder URL points nowhere: if suggest() ever called it, the result would show a provider error. */
    private final GeoService geo = new GeoService(REPO, null, "http://127.0.0.1:9/never-called", "test", Clock.systemUTC());

    @Test
    void typingDiuSuggestsDaffodilInternationalUniversity() {
        String json = geo.suggest("DIU", "en");
        assertTrue(json.startsWith("{\"zones\":[{\"id\":9,"), json);
        assertTrue(json.contains("\"name\":\"Daffodil International University\""), json);
        assertTrue(json.contains("\"lat\":23.879092"), json);
        assertFalse(json.contains("places"), "no geocoder results in live suggestions");
        assertFalse(json.contains("Dhanmondi"), json);
    }

    @Test
    void banglaNamesAndPartialWords() {
        assertTrue(geo.suggest("ড্যাফো", "bn").contains("\"name\":\"ড্যাফোডিল ইন্টারন্যাশনাল ইউনিভার্সিটি\""));
        assertTrue(geo.suggest("dhanm", "en").contains("Dhanmondi 27"));
    }

    @Test
    void noMatchAndTooShortQueriesGiveAnEmptyList() {
        assertEquals("{\"zones\":[]}", geo.suggest("xyzqq", "en"));
        assertEquals("{\"zones\":[]}", geo.suggest("d", "en"));
        assertEquals("{\"zones\":[]}", geo.suggest(null, "en"));
        assertEquals("{\"zones\":[]}", geo.suggest("   ", "en"));
    }
}
