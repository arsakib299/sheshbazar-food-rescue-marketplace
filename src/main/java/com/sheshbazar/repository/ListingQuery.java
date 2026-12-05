package com.sheshbazar.repository;

import com.sheshbazar.model.GeoPoint;
import com.sheshbazar.model.ListingType;
import com.sheshbazar.model.ProductCategory;

import java.time.Instant;

/**
 * SQL-level filter for the marketplace. {@code now} and {@code expiryCutoff} come from the injectable clock;
 * {@code box} is the bounding-box pre-filter for radius search.
 */
public record ListingQuery(String text, ProductCategory category, ListingType type, Long shopId,
                           GeoPoint.BoundingBox box, Instant now, Instant expiryCutoff, int limit,
                           com.sheshbazar.model.DietaryTag diet, com.sheshbazar.model.DietaryTag freeFrom) {
}
