package com.sheshbazar.model;

public enum ProductCategory {
    BAKERY, MEALS, SWEETS, GROCERY, DAIRY, PRODUCE, SNACKS, BEVERAGES, PERSONAL_CARE, HOUSEHOLD;

    public boolean isFood() {
        return this != PERSONAL_CARE && this != HOUSEHOLD;
    }

    /** The category and the item type must agree: shampoo is never "cooked food". */
    public boolean fits(FoodType type) {
        return isFood() == type.isFood();
    }
}
