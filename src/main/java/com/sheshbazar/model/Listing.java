package com.sheshbazar.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Abstraction + Inheritance: something a customer can reserve. Subclasses decide how the payable
 * price, stock and availability are computed ({@link SingleItemListing}, {@link RescueBoxListing}).
 */
public abstract class Listing {
    private long id;
    private long shopId;
    private String title;
    private String description;
    private DietaryTags dietaryTags = DietaryTags.NONE;
    private ProductCategory category;
    private FoodType foodType;
    private Money originalPrice;
    private Money floorPrice;
    private PickupWindow pickupWindow;
    private ExpiryWindow expiryWindow;
    private ListingStatus status = ListingStatus.ACTIVE;
    private int reportCount;
    private Instant createdAt;
    /** View-only data filled by queries. */
    private Shop shop;
    private Double distanceKm;
    /** Photo of the listed product (single-item listings only); version 0 means no photo. */
    private long imageProductId;
    private long imageVersion;
    private String imageCredit;
    private String imageLicense;
    private String imageLicenseUrl;
    private String imageSourceUrl;

    /** Polymorphism: price the customer pays per unit right now. */
    public abstract Money getPayablePrice();

    /** Polymorphism: whether the listing can be reserved at {@code now}. */
    public abstract boolean isAvailableAt(Instant now);

    public abstract int getStock();

    public abstract ListingType getType();

    /** Common rule for both subclasses: active, inside its selling window and before pickup closes. */
    protected boolean isOpenAt(Instant now) {
        return status == ListingStatus.ACTIVE
                && expiryWindow.isOpenAt(now)
                && !pickupWindow.hasEnded(now);
    }

    /** The instant the listing stops being sellable (used for countdowns). */
    public Instant getEndsAt() {
        Instant sellUntil = expiryWindow.getSellUntil();
        Instant pickupEnd = pickupWindow.getEnd();
        return sellUntil.isBefore(pickupEnd) ? sellUntil : pickupEnd;
    }

    public Duration remainingAt(Instant now) {
        Duration d = Duration.between(now, getEndsAt());
        return d.isNegative() ? Duration.ZERO : d;
    }

    public Money getSavingsPerUnit() {
        return originalPrice.minusOrZero(getPayablePrice());
    }

    public int getDiscountPercent() {
        return getPayablePrice().percentBelow(originalPrice);
    }

    public boolean isSoldOut() {
        return getStock() <= 0;
    }

    public boolean isRescueBox() {
        return getType() == ListingType.RESCUE_BOX;
    }

    /** State pattern: validated listing status change. */
    public void changeStatus(ListingStatus next) {
        this.status = status.transitionTo(next);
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public Money getOriginalPrice() {
        return originalPrice;
    }

    public void setOriginalPrice(Money originalPrice) {
        this.originalPrice = originalPrice;
    }

    public Money getFloorPrice() {
        return floorPrice;
    }

    public void setFloorPrice(Money floorPrice) {
        this.floorPrice = floorPrice;
    }

    public PickupWindow getPickupWindow() {
        return pickupWindow;
    }

    public void setPickupWindow(PickupWindow pickupWindow) {
        this.pickupWindow = pickupWindow;
    }

    public ExpiryWindow getExpiryWindow() {
        return expiryWindow;
    }

    public void setExpiryWindow(ExpiryWindow expiryWindow) {
        this.expiryWindow = expiryWindow;
    }

    public ListingStatus getStatus() {
        return status;
    }

    public void setStatus(ListingStatus status) {
        this.status = status;
    }

    public int getReportCount() {
        return reportCount;
    }

    public void setReportCount(int reportCount) {
        this.reportCount = reportCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Shop getShop() {
        return shop;
    }

    public void setShop(Shop shop) {
        this.shop = shop;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public long getImageProductId() {
        return imageProductId;
    }

    public long getImageVersion() {
        return imageVersion;
    }

    public boolean isHasImage() {
        return imageVersion > 0 && imageProductId > 0;
    }

    /** Sets the photo reference; the attribution values are null for a seller's own upload. */
    public void setImage(long productId, long version, String credit, String license, String licenseUrl, String sourceUrl) {
        this.imageProductId = productId;
        this.imageVersion = version;
        this.imageCredit = credit;
        this.imageLicense = license;
        this.imageLicenseUrl = licenseUrl;
        this.imageSourceUrl = sourceUrl;
    }

    public String getImageCredit() {
        return imageCredit;
    }

    public String getImageLicense() {
        return imageLicense;
    }

    public String getImageLicenseUrl() {
        return imageLicenseUrl;
    }

    public String getImageSourceUrl() {
        return imageSourceUrl;
    }
}
