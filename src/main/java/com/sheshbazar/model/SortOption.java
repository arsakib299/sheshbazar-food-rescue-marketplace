package com.sheshbazar.model;

import java.util.Comparator;

/** Marketplace sort orders, each backed by a Comparator (Collections: sorted lists of deals). */
public enum SortOption {
    NEAREST(Comparator.comparing(Listing::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Listing::getEndsAt)),
    DISCOUNT(Comparator.comparingInt(Listing::getDiscountPercent).reversed()
            .thenComparing(Listing::getEndsAt)),
    EXPIRING(Comparator.comparing(Listing::getEndsAt)
            .thenComparing(Comparator.comparingInt(Listing::getDiscountPercent).reversed()));

    private final Comparator<Listing> comparator;

    SortOption(Comparator<Listing> comparator) {
        this.comparator = comparator;
    }

    public Comparator<Listing> comparator() {
        return comparator;
    }
}
