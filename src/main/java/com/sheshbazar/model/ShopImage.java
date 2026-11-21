package com.sheshbazar.model;

import java.time.Instant;

/** A processed (validated, resized and re-encoded) shop logo or cover photo. */
public record ShopImage(long shopId, ShopImageKind kind, String contentType, byte[] data, Instant updatedAt) {
}
