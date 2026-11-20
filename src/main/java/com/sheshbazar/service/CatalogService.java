package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.util.FormValidator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Seller catalogue: products and their expiry-tracked batches. */
public class CatalogService {
    private final ProductRepository products;
    private final BatchRepository batches;
    private final ListingRepository listings;
    private final ShopService shopService;
    private final TransactionManager tx;
    private final Clock clock;

    public CatalogService(ProductRepository products, BatchRepository batches, ListingRepository listings,
                          ShopService shopService, TransactionManager tx, Clock clock) {
        this.products = products;
        this.batches = batches;
        this.listings = listings;
        this.shopService = shopService;
        this.tx = tx;
        this.clock = clock;
    }

    private long shopId(long sellerId) {
        return shopService.shopOf(sellerId).getId();
    }

    /** All products of the seller's shop with their (non-removed) batches attached. */
    public List<Product> productsWithBatches(long sellerId) {
        long shopId = shopId(sellerId);
        List<Product> list = products.findByShop(shopId);
        Map<Long, Product> byId = list.stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        for (Batch b : batches.findByShop(shopId)) {
            Product p = byId.get(b.getProductId());
            if (p != null) {
                p.addBatch(b);
            }
        }
        return list;
    }

    public Product product(long sellerId, long productId) {
        return productsWithBatches(sellerId).stream().filter(p -> p.getId() == productId).findFirst()
                .orElseThrow(NotFoundException::new);
    }

    public Product addProduct(long sellerId, Map<String, String> form) {
        FormValidator v = new FormValidator();
        Product p = new Product();
        p.setShopId(shopId(sellerId));
        p.setName(v.required("name", form.get("name"), 120));
        p.setDescription(v.optional("description", form.get("description"), 500));
        p.setCategory(v.enumValue("category", ProductCategory.class, form.get("category")));
        p.setFoodType(v.enumValue("foodType", FoodType.class, form.get("foodType")));
        p.setUnit(v.required("unit", form.get("unit"), 40));
        Money original = v.money("originalPrice", form.get("originalPrice"), false);
        Money floor = v.money("floorPrice", form.get("floorPrice"), true);
        if (original != null && floor != null && original.isLessThan(floor)) {
            v.reject("floorPrice", "validation.floorAbovePrice");
        }
        v.throwIfInvalid();
        p.setPricing(original, floor);
        p.setCreatedAt(clock.instant());
        products.insert(p);
        return p;
    }

    public Batch addBatch(long sellerId, long productId, Map<String, String> form) {
        Product product = product(sellerId, productId);
        FormValidator v = new FormValidator();
        String number = v.required("batchNumber", form.get("batchNumber"), 40);
        int qty = v.intRange("quantity", form.get("quantity"), 1, 10_000);
        Instant expiry = v.dateTime("expiryAt", form.get("expiryAt"));
        Instant now = clock.instant();
        if (expiry != null && !expiry.isAfter(now)) {
            v.reject("expiryAt", "validation.expiryPast");
        }
        if (expiry != null && expiry.isAfter(now.plus(Duration.ofDays(730)))) {
            v.reject("expiryAt", "validation.range");
        }
        if (!number.isEmpty() && batches.existsNumber(product.getId(), number)) {
            v.reject("batchNumber", "validation.batchNumberTaken");
        }
        v.throwIfInvalid();
        Batch batch = new Batch(product.getId(), number, qty, expiry, now);
        batches.insert(batch);
        batch.setProductName(product.getName());
        batch.setFoodType(product.getFoodType());
        return batch;
    }

    /** Removes a batch from sale (State: -> REMOVED) and hides its listing. */
    public void removeBatch(long sellerId, long batchId) {
        tx.run(() -> {
            Batch batch = ownedBatch(shopId(sellerId), batchId);
            batch.changeStatus(BatchStatus.REMOVED);
            batches.updateStatus(batchId, BatchStatus.REMOVED);
            listings.expireByBatch(batchId);
        });
    }

    public void setProductActive(long sellerId, long productId, boolean active) {
        product(sellerId, productId);
        products.setActive(productId, active);
    }

    private Batch ownedBatch(long shopId, long batchId) {
        return batches.findByShop(shopId).stream().filter(b -> b.getId() == batchId).findFirst()
                .orElseThrow(NotFoundException::new);
    }
}
