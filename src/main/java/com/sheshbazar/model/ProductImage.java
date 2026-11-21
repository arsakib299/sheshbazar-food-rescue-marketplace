package com.sheshbazar.model;

import java.time.Instant;

/**
 * A processed (validated, resized and re-encoded) product photo. The attribution fields are set only for
 * imported freely licensed photos; a seller's own upload leaves them null.
 */
public record ProductImage(long productId, String contentType, byte[] data, Instant updatedAt,
                           String sourceUrl, String credit, String license, String licenseUrl) {

    public static ProductImage upload(long productId, String contentType, byte[] data, Instant at) {
        return new ProductImage(productId, contentType, data, at, null, null, null, null);
    }
}
