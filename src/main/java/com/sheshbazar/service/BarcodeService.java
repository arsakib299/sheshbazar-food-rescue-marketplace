package com.sheshbazar.service;

import com.sheshbazar.model.Barcode;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.util.Json;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * What is behind a barcode, so a seller types less: first the shop's own product (then only stock is added), then what
 * another SheshBazar shop entered, then the free Open Food Facts / Open Beauty Facts databases. Prices and photos of
 * other shops are never passed on, and everything filled in can be changed before saving.
 */
public class BarcodeService {
    private static final Logger LOG = Logger.getLogger(BarcodeService.class.getName());
    private static final int MAX_KEPT = 500;

    public enum Source {
        OWN, SHOPS, OPEN_FACTS, NONE
    }

    /** {@code productId} is only set for the shop's own product. */
    public record Found(Source source, long productId, String name, String unit, ProductCategory category, FoodType type) {
    }

    private static final Found NOTHING = new Found(Source.NONE, 0, null, null, null, null);

    private final ProductRepository products;
    private final ShopService shopService;
    private final String siteUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final Map<String, Found> kept = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Found> eldest) {
            return size() > MAX_KEPT;
        }
    };

    public BarcodeService(ProductRepository products, ShopService shopService, String siteUrl) {
        this.products = products;
        this.shopService = shopService;
        this.siteUrl = siteUrl;
    }

    /** Null when the number is not a barcode. */
    public Found find(long sellerId, String value) {
        String code = Barcode.parse(value);
        if (code == null) {
            return null;
        }
        return products.findByBarcode(shopService.shopOf(sellerId).getId(), code)
                .map(p -> new Found(Source.OWN, p.getId(), p.getName(), p.getUnit(), p.getCategory(), p.getFoodType()))
                .or(() -> products.findAnyByBarcode(code).map(BarcodeService::shared))
                .orElseGet(() -> openFacts(code));
    }

    private static Found shared(Product p) {
        return new Found(Source.SHOPS, 0, p.getName(), p.getUnit(), p.getCategory(), p.getFoodType());
    }

    private Found openFacts(String code) {
        synchronized (kept) {
            if (kept.containsKey(code)) {
                return kept.get(code);
            }
        }
        try {
            Found found = read(ask("world.openfoodfacts.org", code), true);
            if (found.source() == Source.NONE) {
                found = read(ask("world.openbeautyfacts.org", code), false);
            }
            synchronized (kept) {
                kept.put(code, found);
            }
            return found;
        } catch (java.io.IOException e) {
            LOG.log(Level.INFO, "Open Food Facts did not answer: " + e.getMessage());
            return NOTHING; // not remembered: the next scan asks again
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return NOTHING;
        }
    }

    private String ask(String host, String code) throws java.io.IOException, InterruptedException {
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create("https://" + host + "/api/v2/product/" + code
                        + ".json?fields=product_name,brands,quantity,categories_tags")).timeout(Duration.ofSeconds(5))
                .header("User-Agent", "SheshBazar/1.0 (+" + siteUrl + ")").build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200 && r.statusCode() != 404) {
            throw new java.io.IOException(host + " answered " + r.statusCode());
        }
        return r.body();
    }

    /** Reads the few fields we asked for. */
    static Found read(String json, boolean food) {
        String name = Json.field(json, "product_name");
        if (name == null || name.isBlank()) {
            return NOTHING;
        }
        String brand = Json.field(json, "brands");
        if (brand != null && !brand.isBlank()) {
            String first = brand.split(",")[0].trim();
            if (!name.toLowerCase(java.util.Locale.ROOT).contains(first.toLowerCase(java.util.Locale.ROOT))) {
                name = first + " " + name;
            }
        }
        String unit = Json.field(json, "quantity");
        if (unit != null) {
            unit = unit.replaceAll("\\s*[e\u212e]$", ""); // the "estimated" sign printed after the weight
        }
        return new Found(Source.OPEN_FACTS, 0, cut(name.trim(), 120), unit == null || unit.isBlank() ? null : cut(unit.trim(), 40),
                food ? category(json) : ProductCategory.PERSONAL_CARE, food ? FoodType.PACKAGED : FoodType.NON_FOOD);
    }

    private static ProductCategory category(String json) {
        if (json.contains("en:beverages")) {
            return ProductCategory.BEVERAGES;
        }
        if (json.contains("en:dairies")) {
            return ProductCategory.DAIRY;
        }
        if (json.contains("en:biscuits") || json.contains("en:snacks")) {
            return ProductCategory.SNACKS;
        }
        return json.contains("en:breads") ? ProductCategory.BAKERY : ProductCategory.GROCERY;
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max).trim();
    }
}
