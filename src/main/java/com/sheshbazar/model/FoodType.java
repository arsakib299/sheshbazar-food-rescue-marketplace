package com.sheshbazar.model;

public enum FoodType {
    COOKED, BAKERY, PACKAGED, PRODUCE, NON_FOOD;

    public boolean isFood() {
        return this != NON_FOOD;
    }
}
