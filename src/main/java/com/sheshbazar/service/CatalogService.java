package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.policy.FoodSafetyPolicyFactory;
import com.sheshbazar.model.CookedStorage;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.ProductImage;
import com.sheshbazar.repository.BatchRepository;
import com.sheshbazar.repository.ListingRepository;
import com.sheshbazar.repository.ProductImageRepository;
import com.sheshbazar.repository.ProductRepository;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.ImageProcessor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Seller catalogue: products and their expiry-tracked batches. */
public class CatalogService {
    private final ProductRepository products;
    private final BatchRepository batches;
    private final ListingRepository listings;
    private final ProductImageRepository images;
    private final ShopService shopService;
    private final TransactionManager tx;
    private final Clock clock;

    public CatalogService(ProductRepository products, BatchRepository batches, ListingRepository listings, ProductImageRepository images,
                          ShopService shopService, TransactionManager tx, Clock clock) {
        this.products = products;
        this.batches = batches;
        this.listings = listings;
        this.images = images;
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
        return addProduct(sellerId, form, null);
    }

    /**
     * Adds a product with an optional photo. The form is validated first, then the photo (type by content, size,
     * pixel limits), so nothing is saved unless both are valid; product and photo are stored in one transaction.
     * The quantity and expiry are required too and become the first batch, "B-1".
     */
    public Product addProduct(long sellerId, Map<String, String> form, byte[] photo) {
        FormValidator v = new FormValidator();
        Product p = validProduct(v, sellerId, form);
        Instant now = p.getCreatedAt();
        int quantity = v.required("quantity", form.get("quantity"), 10).isEmpty() ? 0
                : v.intRange("quantity", form.get("quantity"), 1, 10_000);
        Instant expiry = expiry(v, p.getFoodType(), form, now);
        v.throwIfInvalid();
        ImageProcessor.Result image = photo == null ? null : ImageProcessor.process(photo, ImageProcessor.PRODUCT);
        return tx.inTransaction(() -> {
            products.insert(p);
            if (image != null) {
                images.save(ProductImage.upload(p.getId(), image.contentType(), image.data(), p.getCreatedAt()));
                p.setImageVersion(p.getCreatedAt().toEpochMilli());
            }
            Batch first = new Batch(p.getId(), "B-1", quantity, expiry, now);
            batches.insert(first);
            p.addBatch(first);
            return p;
        });
    }

    private Product validProduct(FormValidator v, long sellerId, Map<String, String> form) {
        Product p = new Product();
        p.setShopId(shopId(sellerId));
        p.setName(v.required("name", form.get("name"), 120));
        p.setDescription(v.optional("description", form.get("description"), 500));
        p.setDietaryTags(v.dietaryTags("diet", form.get("dietaryTags")));
        p.setCategory(v.enumValue("category", ProductCategory.class, form.get("category")));
        p.setFoodType(v.enumValue("foodType", FoodType.class, ProductCategory.itemType(p.getCategory(), form.get("foodType"))));
        if (p.getCategory() != null && p.getFoodType() != null && !p.getCategory().fits(p.getFoodType())) {
            v.reject("foodType", "validation.choice");
        }
        if (p.getFoodType() == FoodType.NON_FOOD) {
            p.setDietaryTags(com.sheshbazar.model.DietaryTags.NONE); // diets and allergens are about food
        }
        p.setBarcode(barcode(v, p.getShopId(), 0, form.get("barcode")));
        p.setUnit(v.required("unit", form.get("unit"), 40));
        Money original = v.money("originalPrice", form.get("originalPrice"), false);
        Money floor = v.money("floorPrice", form.get("floorPrice"), true);
        if (original != null && floor != null && original.isLessThan(floor)) {
            v.reject("floorPrice", "validation.floorAbovePrice");
        } else if (original != null && floor != null) {
            p.setPricing(original, floor);
        }
        p.setCreatedAt(clock.instant());
        return p;
    }

    /** Optional; must be a real barcode that no other product of the shop uses. */
    private String barcode(FormValidator v, long shopId, long productId, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String code = com.sheshbazar.model.Barcode.parse(value);
        if (code == null) {
            v.reject("barcode", "validation.barcode");
        } else if (products.findByBarcode(shopId, code).filter(other -> other.getId() != productId).isPresent()) {
            v.reject("barcode", "validation.barcodeTaken");
        }
        return code;
    }

    public void saveBarcode(long sellerId, long productId, String value) {
        Product p = product(sellerId, productId);
        FormValidator v = new FormValidator();
        String code = barcode(v, p.getShopId(), productId, value);
        v.throwIfInvalid();
        products.updateBarcode(productId, code);
    }

    /** Uploads or replaces the photo of one of the seller's own products. */
    public void saveImage(long sellerId, long productId, byte[] upload) {
        product(sellerId, productId);
        ImageProcessor.Result r = ImageProcessor.process(upload, ImageProcessor.PRODUCT);
        images.save(ProductImage.upload(productId, r.contentType(), r.data(), clock.instant()));
    }

    /** Removes the photo of one of the seller's own products; the product is then shown without a picture. */
    public void removeImage(long sellerId, long productId) {
        product(sellerId, productId);
        images.delete(productId);
    }

    public Optional<ProductImage> image(long productId) {
        return images.find(productId);
    }

    /** The shop a product belongs to (used to decide who may see its photo). */
    public Optional<Long> shopIdOf(long productId) {
        return products.findById(productId).map(Product::getShopId);
    }

    /** Result of importing one freely licensed photo for an existing product. */
    public enum ImportResult { SAVED, ALREADY_HAS_IMAGE, NO_SUCH_PRODUCT, NAME_MISMATCH }

    /**
     * Assigns an imported photo to an existing product, but only if the product still has the expected name and
     * has no photo yet: a seller's own upload is never overwritten, and nothing else about the product changes.
     */
    public ImportResult importImage(long productId, String expectedName, byte[] photo,
                                    String sourceUrl, String credit, String license, String licenseUrl) {
        Optional<Product> found = products.findById(productId);
        if (found.isEmpty()) {
            return ImportResult.NO_SUCH_PRODUCT;
        }
        if (!found.get().getName().equals(expectedName)) {
            return ImportResult.NAME_MISMATCH;
        }
        if (found.get().isHasImage()) {
            return ImportResult.ALREADY_HAS_IMAGE;
        }
        ImageProcessor.Result r = ImageProcessor.process(photo, ImageProcessor.PRODUCT);
        boolean saved = images.saveIfAbsent(new ProductImage(productId, r.contentType(), r.data(), clock.instant(),
                sourceUrl, credit, license, licenseUrl));
        return saved ? ImportResult.SAVED : ImportResult.ALREADY_HAS_IMAGE;
    }

    /** The form gives the cooking time and storage instead of an exact expiry. */
    static boolean usesCookingTime(Map<String, String> form) {
        String kept = form.get("keptAs");
        // The seller's form always sends cookedAt; without a storage choice it must be rejected, not read as "exact".
        return !"EXACT".equals(kept) && (kept != null && !kept.isBlank() || form.get("cookedAt") != null);
    }

    /** The shop typed for how many more hours the item stays good. */
    static boolean usesOwnHours(Map<String, String> form) {
        return "EXACT".equals(form.get("keptAs")) && form.get("keptHours") != null;
    }

    /** That many hours from now; null (with a message on the form) when the number is missing or out of range. */
    static Instant ownHours(FormValidator v, Map<String, String> form, Instant now) {
        String typed = form.get("keptHours").trim();
        if (!typed.matches("\\d{1,3}") || Integer.parseInt(typed) < CookedStorage.FEWEST_HOURS
                || Integer.parseInt(typed) > CookedStorage.LONGEST.toHours()) {
            v.reject("keptHours", "cooked.hoursRange");
            return null;
        }
        return now.plus(Duration.ofHours(Integer.parseInt(typed)));
    }

    /** Cooking time plus the safe time for that storage, and the shop's own small change; null (with a message on the form) when it cannot be sold. */
    static Instant cookedExpiry(FormValidator v, Map<String, String> form, Instant now) {
        CookedStorage kept = v.enumValue("keptAs", CookedStorage.class, form.get("keptAs"));
        Instant cookedAt = v.dateTime("cookedAt", form.get("cookedAt"));
        String change = form.get("keptAdjust");
        int minutes = change == null || change.isBlank() ? 0
                : v.intRange("keptAdjust", change, -CookedStorage.MAX_ADJUST_MINUTES, CookedStorage.MAX_ADJUST_MINUTES);
        if (kept == null || cookedAt == null) {
            return null;
        }
        if (cookedAt.isAfter(now)) {
            v.reject("cookedAt", "cooked.future");
            return null;
        }
        Instant until = kept.safeUntil(cookedAt).plus(Duration.ofMinutes(minutes));
        if (!until.isAfter(now.plus(FoodSafetyPolicyFactory.forType(FoodType.COOKED).minimumBuffer()))) {
            v.reject("cookedAt", "cooked.late");
            return null;
        }
        return until;
    }

    public Batch addBatch(long sellerId, long productId, Map<String, String> form) {
        Product product = product(sellerId, productId);
        FormValidator v = new FormValidator();
        String number = v.required("batchNumber", form.get("batchNumber"), 40);
        int qty = v.intRange("quantity", form.get("quantity"), 1, 10_000);
        Instant now = clock.instant();
        Instant expiry = expiry(v, product.getFoodType(), form, now);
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

    /** The expiry of new stock: worked out for cooked items, otherwise as printed on the pack. */
    private static Instant expiry(FormValidator v, FoodType type, Map<String, String> form, Instant now) {
        boolean cooked = type == FoodType.COOKED;
        if (cooked && usesOwnHours(form)) {
            return ownHours(v, form, now);
        }
        boolean workedOut = cooked && usesCookingTime(form);
        Instant expiry = workedOut ? cookedExpiry(v, form, now) : v.dateTime("expiryAt", form.get("expiryAt"));
        if (cooked && !workedOut && expiry != null && expiry.isAfter(now.plus(CookedStorage.LONGEST))) {
            v.reject("expiryAt", "cooked.tooLong");
        }
        if (expiry != null && !expiry.isAfter(now)) {
            v.reject("expiryAt", "validation.expiryPast");
        }
        if (expiry != null && expiry.isAfter(now.plus(Duration.ofDays(730)))) {
            v.reject("expiryAt", "validation.range");
        }
        return expiry;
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

    /** Changes a product's dietary tags; its open deals show the new tags right away. */
    public void saveDietaryTags(long sellerId, long productId, String csv) {
        product(sellerId, productId);
        FormValidator v = new FormValidator();
        String tags = v.dietaryTags("diet", csv).toDb();
        v.throwIfInvalid();
        tx.run(() -> {
            products.updateDietaryTags(productId, tags);
            listings.updateDietaryTagsForProduct(productId, tags);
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
