package com.sheshbazar.model;

public enum FoodType {
    COOKED, BAKERY, PACKAGED, PRODUCE, NON_FOOD;

    /** What a seller chooses from; NON_FOOD follows from the category OTHER (see ProductCategory.itemType). */
    public static final java.util.List<FoodType> CHOICES = java.util.List.of(COOKED, BAKERY, PACKAGED, PRODUCE);

    public boolean isFood() {
        return this != NON_FOOD;
    }
}
