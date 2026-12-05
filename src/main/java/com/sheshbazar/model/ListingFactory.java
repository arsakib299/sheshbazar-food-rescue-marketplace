package com.sheshbazar.model;

import java.time.Instant;

/** Factory pattern: the single place that decides which {@link Listing} subclass to build. */
public final class ListingFactory {

    private ListingFactory() {
    }

    /** Empty instance of the right subclass, used by the JDBC mapper. */
    public static Listing blank(ListingType type) {
        return switch (type) {
            case SINGLE -> new SingleItemListing();
            case RESCUE_BOX -> new RescueBoxListing();
        };
    }

    public static SingleItemListing singleItem(Product product, Batch batch, PickupWindow pickup,
                                               ExpiryWindow expiry, Instant now) {
        SingleItemListing l = new SingleItemListing();
        l.setShopId(product.getShopId());
        l.setProductId(product.getId());
        l.setBatch(batch);
        l.setTitle(product.getName());
        l.setDescription(product.getDescription());
        l.setDietaryTags(product.getDietaryTags());
        l.setCategory(product.getCategory());
        l.setFoodType(product.getFoodType());
        l.setOriginalPrice(product.getOriginalPrice());
        l.setFloorPrice(product.getFloorPrice());
        l.setPickupWindow(pickup);
        l.setExpiryWindow(expiry);
        l.setCreatedAt(now);
        return l;
    }

    public static RescueBoxListing rescueBox(long shopId, String title, String description, ProductCategory category,
                                             FoodType foodType, Money boxPrice, Money minimumValue, int count,
                                             PickupWindow pickup, ExpiryWindow expiry, Instant now) {
        if (count <= 0) {
            throw new IllegalArgumentException("Box count must be positive");
        }
        if (!boxPrice.isLessThan(minimumValue)) {
            throw new IllegalArgumentException("Declared value must exceed the box price");
        }
        RescueBoxListing l = new RescueBoxListing();
        l.setShopId(shopId);
        l.setTitle(title);
        l.setDescription(description);
        l.setCategory(category);
        l.setFoodType(foodType);
        l.setOriginalPrice(minimumValue);
        l.setFloorPrice(boxPrice);
        l.setBoxTotal(count);
        l.setBoxRemaining(count);
        l.setPickupWindow(pickup);
        l.setExpiryWindow(expiry);
        l.setCreatedAt(now);
        return l;
    }
}
