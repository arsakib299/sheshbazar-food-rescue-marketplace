package com.sheshbazar.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A product a shop sells; it owns many {@link Batch}es with their own expiry (Composition). */
public class Product {
    private long id;
    private long shopId;
    private String name;
    private String description;
    private DietaryTags dietaryTags = DietaryTags.NONE;
    private String barcode;
    private ProductCategory category;
    private FoodType foodType;
    private String unit;
    private Money originalPrice;
    private Money floorPrice;
    private boolean active = true;
    private Instant createdAt;
    /** Epoch millis of the photo's last change (cache-busting URL part); 0 when the product has no photo. */
    private long imageVersion;
    private final List<Batch> batches = new ArrayList<>();

    public Product() {
    }

    /** Copy constructor: used to relist from a saved template. Identity and batches are not copied. */
    public Product(Product template) {
        this.shopId = template.shopId;
        this.name = template.name;
        this.description = template.description;
        this.dietaryTags = template.dietaryTags;
        this.category = template.category;
        this.foodType = template.foodType;
        this.unit = template.unit;
        this.originalPrice = template.originalPrice;
        this.floorPrice = template.floorPrice;
        this.active = true;
    }

    /** Encapsulation: the floor can never exceed the regular price. */
    public void setPricing(Money original, Money floor) {
        if (original.isZero()) {
            throw new IllegalArgumentException("Price must be positive");
        }
        if (original.isLessThan(floor)) {
            throw new IllegalArgumentException("Minimum price cannot exceed the regular price");
        }
        this.originalPrice = original;
        this.floorPrice = floor;
    }

    public int getTotalStock() {
        return batches.stream().filter(b -> b.getStatus() == BatchStatus.ACTIVE).mapToInt(Batch::getQuantity).sum();
    }

    public void addBatch(Batch batch) {
        batches.add(batch);
    }

    public List<Batch> getBatches() {
        return Collections.unmodifiableList(batches);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getShopId() {
        return shopId;
    }

    public void setShopId(long shopId) {
        this.shopId = shopId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public DietaryTags getDietaryTags() {
        return dietaryTags;
    }

    public void setDietaryTags(DietaryTags dietaryTags) {
        this.dietaryTags = dietaryTags == null ? DietaryTags.NONE : dietaryTags;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public FoodType getFoodType() {
        return foodType;
    }

    public void setFoodType(FoodType foodType) {
        this.foodType = foodType;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Money getOriginalPrice() {
        return originalPrice;
    }

    public Money getFloorPrice() {
        return floorPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public long getImageVersion() {
        return imageVersion;
    }

    public void setImageVersion(long imageVersion) {
        this.imageVersion = imageVersion;
    }

    public boolean isHasImage() {
        return imageVersion > 0;
    }
}
