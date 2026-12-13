package com.sheshbazar.model;

/** The site is about food; OTHER is the one place for anything else a shop wants to sell. */
public enum ProductCategory {
    BAKERY, MEALS, SWEETS, GROCERY, DAIRY, PRODUCE, SNACKS, BEVERAGES, OTHER;

    public boolean isFood() {
        return this != OTHER;
    }

    /** The category and the item type must agree: shampoo is never "cooked food". */
    public boolean fits(FoodType type) {
        return isFood() == type.isFood();
    }

    /** The item type to save: other items have only one, so the seller is not asked for it. */
    public static String itemType(ProductCategory category, String typed) {
        return category == null || category.isFood() ? typed : FoodType.NON_FOOD.name();
    }
}
