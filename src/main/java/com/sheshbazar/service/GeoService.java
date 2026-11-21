package com.sheshbazar.service;

import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.Listing;
import com.sheshbazar.model.SearchCriteria;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.SortOption;
import com.sheshbazar.model.Zone;
import com.sheshbazar.repository.ZoneRepository;
import com.sheshbazar.util.Json;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Location map backend. Proxies place search and reverse geocoding to a Nominatim-compatible service
 * (OpenStreetMap by default) so the browser never talks to it directly; respects its usage policy with
 * one request per second, an identifying User-Agent and a response cache. Local pickup zones are matched
 * first, so campus zones such as DIU are found even when the geocoder is unreachable.
 */
public class GeoService {
    private static final Logger LOG = Logger.getLogger(GeoService.class.getName());
    private static final Duration MIN_INTERVAL = Duration.ofMillis(1100);
    private static final Duration CACHE_TTL = Duration.ofHours(6);
    private static final int CACHE_SIZE = 500;
    private static final double NEARBY_SHOP_KM = 5;
    private static final int NEARBY_ZONES = 5;
    private static final int SUGGEST_LIMIT = 8;

    private final ZoneRepository zones;
    private final MarketplaceService marketplace;
    private final String baseUrl;
    private final String userAgent;
    private final Clock clock;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Object throttle = new Object();
    private Instant lastCall = Instant.EPOCH;
    /** Collections: access-ordered LinkedHashMap used as a small LRU cache. */
    private final Map<String, Cached> cache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Cached> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    /**
     * @param realClock wall-clock time on purpose (not the demo clock): throttling and caching for an external
     *                  service must not jump when the admin fast-forwards application time.
     */
    public GeoService(ZoneRepository zones, MarketplaceService marketplace, String baseUrl, String userAgent, Clock realClock) {
        this.zones = zones;
        this.marketplace = marketplace;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.userAgent = userAgent;
        this.clock = realClock;
    }

    /** {"zones":[matching pickup zones], "places":[geocoder results], "providerError":bool}. */
    public String search(String query, String lang) {
        String q = query == null ? "" : query.trim();
        if (q.length() > 100) {
            q = q.substring(0, 100);
        }
        StringJoiner zoneJson = new StringJoiner(",", "[", "]");
        if (!q.isEmpty()) {
            for (Zone z : zones.findAll()) {
                if (z.matches(q)) {
                    zoneJson.add(zoneObject(z, lang, null));
                }
            }
        }
        String places = "[]";
        boolean providerError = false;
        if (q.length() >= 3) {
            String url = baseUrl + "/search?format=jsonv2&addressdetails=1&limit=6&countrycodes=bd&q="
                    + URLEncoder.encode(q, StandardCharsets.UTF_8) + "&accept-language=" + acceptLanguage(lang);
            String body = fetch(url, '[');
            if (body == null) {
                providerError = true;
            } else {
                places = body;
            }
        }
        return "{\"zones\":" + zoneJson + ",\"places\":" + places + ",\"providerError\":" + providerError + "}";
    }

    /**
     * Live suggestions while the customer types: matching SheshBazar pickup zones only, {"zones":[...]}.
     * Never calls the external geocoder, because the OpenStreetMap Nominatim usage policy does not allow
     * autocomplete; full place/address search stays an explicit action ({@link #search}).
     */
    public String suggest(String query, String lang) {
        String q = query == null ? "" : query.trim();
        if (q.length() > 100) {
            q = q.substring(0, 100);
        }
        StringJoiner zoneJson = new StringJoiner(",", "[", "]");
        if (q.length() >= 2) {
            String needle = q;
            zones.findAll().stream().filter(z -> z.matches(needle)).limit(SUGGEST_LIMIT)
                    .forEach(z -> zoneJson.add(zoneObject(z, lang, null)));
        }
        return "{\"zones\":" + zoneJson + "}";
    }

    /** Raw geocoder reverse result for a point (address of a dropped pin), or {"error":"unavailable"}. */
    public String reverse(double lat, double lon, String lang) {
        GeoPoint p = new GeoPoint(lat, lon);
        String url = baseUrl + "/reverse?format=jsonv2&addressdetails=1&zoom=18&lat=" + Json.num(p.getLat())
                + "&lon=" + Json.num(p.getLon()) + "&accept-language=" + acceptLanguage(lang);
        String body = fetch(url, '{');
        return body == null ? "{\"error\":\"unavailable\"}" : body;
    }

    /** Closest pickup zones and shops with live deals around a point, for map markers. */
    public String nearby(double lat, double lon, String lang) {
        GeoPoint origin = new GeoPoint(lat, lon);
        StringJoiner zoneJson = new StringJoiner(",", "[", "]");
        zones.findAll().stream()
                .sorted(Comparator.comparingDouble(z -> z.getCenter().distanceKm(origin)))
                .limit(NEARBY_ZONES)
                .forEach(z -> zoneJson.add(zoneObject(z, lang, z.getCenter().distanceKm(origin))));

        // Shops with at least one deal that can be reserved right now, within 5 km.
        List<Listing> deals = marketplace.search(new SearchCriteria(null, null, null, (int) NEARBY_SHOP_KM,
                SortOption.NEAREST, origin, null, 200));
        Map<Long, int[]> countByShop = new LinkedHashMap<>();
        Map<Long, Listing> firstByShop = new LinkedHashMap<>();
        for (Listing l : deals) {
            countByShop.computeIfAbsent(l.getShopId(), k -> new int[1])[0]++;
            firstByShop.putIfAbsent(l.getShopId(), l);
        }
        StringJoiner shopJson = new StringJoiner(",", "[", "]");
        for (Map.Entry<Long, Listing> e : firstByShop.entrySet()) {
            Shop s = e.getValue().getShop();
            shopJson.add("{\"id\":" + s.getId() + ",\"name\":" + Json.str(s.getName())
                    + ",\"zone\":" + Json.str(s.getZoneName())
                    + ",\"lat\":" + Json.num(s.getLocation().getLat()) + ",\"lon\":" + Json.num(s.getLocation().getLon())
                    + ",\"km\":" + Json.num(e.getValue().getDistanceKm()) + ",\"deals\":" + countByShop.get(e.getKey())[0] + "}");
        }
        return "{\"zones\":" + zoneJson + ",\"shops\":" + shopJson + "}";
    }

    private static String zoneObject(Zone z, String lang, Double km) {
        return "{\"id\":" + z.getId() + ",\"name\":" + Json.str(z.displayName(lang))
                + ",\"locality\":" + Json.str(z.getLocality()) + ",\"type\":" + Json.str(z.getType().name())
                + ",\"popular\":" + z.isPopular()
                + ",\"lat\":" + Json.num(z.getCenter().getLat()) + ",\"lon\":" + Json.num(z.getCenter().getLon())
                + (km == null ? "" : ",\"km\":" + Json.num(km)) + "}";
    }

    private static String acceptLanguage(String lang) {
        return "bn".equals(lang) ? "bn,en" : "en";
    }

    /** Cached, throttled GET; returns null when the provider is unreachable or answers with something unexpected. */
    private String fetch(String url, char expectedStart) {
        Instant now = clock.instant();
        synchronized (cache) {
            Cached hit = cache.get(url);
            if (hit != null && hit.expires().isAfter(now)) {
                return hit.body();
            }
        }
        try {
            String body;
            synchronized (throttle) {
                long waitMs = Duration.between(clock.instant(), lastCall.plus(MIN_INTERVAL)).toMillis();
                if (waitMs > 0) {
                    Thread.sleep(waitMs);
                }
                HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(8))
                        .header("User-Agent", userAgent)
                        .header("Accept", "application/json")
                        .GET().build();
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                lastCall = clock.instant();
                if (response.statusCode() != 200) {
                    LOG.warning("Geocoder answered HTTP " + response.statusCode());
                    return null;
                }
                body = response.body().trim();
            }
            if (body.isEmpty() || body.charAt(0) != expectedStart) {
                return null;
            }
            synchronized (cache) {
                cache.put(url, new Cached(body, now.plus(CACHE_TTL)));
            }
            return body;
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Geocoder unreachable: " + e.getMessage());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private record Cached(String body, Instant expires) {
    }

    /** Lower-case language code accepted by the API ("en" or "bn"). */
    public static String normaliseLang(String lang) {
        return lang == null ? "en" : lang.toLowerCase(Locale.ROOT).startsWith("bn") ? "bn" : "en";
    }
}
