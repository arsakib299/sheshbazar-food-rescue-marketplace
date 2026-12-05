package com.sheshbazar.model;

import java.util.List;

/** Customer search and filter input, already validated by the controller. */
public record SearchCriteria(String text, ProductCategory category, ListingType type, Integer radiusKm,
                             SortOption sort, GeoPoint origin, Long shopId, int limit,
                             DietaryTag diet, DietaryTag freeFrom) {

    public static final List<Integer> RADIUS_OPTIONS = List.of(1, 3, 5, 10);

    /** Without dietary filters. */
    public SearchCriteria(String text, ProductCategory category, ListingType type, Integer radiusKm,
                          SortOption sort, GeoPoint origin, Long shopId, int limit) {
        this(text, category, type, radiusKm, sort, origin, shopId, limit, null, null);
    }

    public SearchCriteria {
        if (diet != null && !diet.isDiet()) {
            diet = null;
        }
        if (freeFrom != null && !freeFrom.isAllergen()) {
            freeFrom = null;
        }
        if (radiusKm != null && !RADIUS_OPTIONS.contains(radiusKm)) {
            radiusKm = null;
        }
        if (sort == null || (sort == SortOption.NEAREST && origin == null)) {
            sort = origin == null ? SortOption.EXPIRING : SortOption.NEAREST;
        }
        if (origin == null) {
            radiusKm = null;
        }
        if (limit <= 0 || limit > 200) {
            limit = 60;
        }
    }

    public String getText() {
        return text;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public ListingType getType() {
        return type;
    }

    public Integer getRadiusKm() {
        return radiusKm;
    }

    public SortOption getSort() {
        return sort;
    }

    public DietaryTag getDiet() {
        return diet;
    }

    public DietaryTag getFreeFrom() {
        return freeFrom;
    }
}
