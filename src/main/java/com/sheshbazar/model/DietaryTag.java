package com.sheshbazar.model;

/**
 * What a seller can say about a food: its diet (vegetarian, vegan, halal) and the common allergens it contains.
 * {@link #NO_ALLERGENS} is the seller's explicit statement that it contains none of the listed allergens; without
 * it (and without any allergen ticked) the allergens are simply "not stated", so a "free from" search never shows
 * a food whose seller said nothing.
 */
public enum DietaryTag {
    VEGETARIAN(false, "bi-flower1"),
    VEGAN(false, "bi-flower2"),
    HALAL(false, "bi-patch-check"),
    NO_ALLERGENS(false, "bi-shield-check"),
    NUTS(true, "bi-exclamation-triangle"),
    MILK(true, "bi-exclamation-triangle"),
    EGG(true, "bi-exclamation-triangle"),
    GLUTEN(true, "bi-exclamation-triangle"),
    FISH(true, "bi-exclamation-triangle"),
    SOY(true, "bi-exclamation-triangle");

    private final boolean allergen;
    private final String icon;

    DietaryTag(boolean allergen, String icon) {
        this.allergen = allergen;
        this.icon = icon;
    }

    public boolean isAllergen() {
        return allergen;
    }

    /** One of the diets a customer can filter for. */
    public boolean isDiet() {
        return this == VEGETARIAN || this == VEGAN || this == HALAL;
    }

    public String getIcon() {
        return icon;
    }

    public String getName() {
        return name();
    }

    /** Message key of the label, e.g. diet.VEGAN. */
    public String getKey() {
        return "diet." + name();
    }

    public static DietaryTag parse(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
