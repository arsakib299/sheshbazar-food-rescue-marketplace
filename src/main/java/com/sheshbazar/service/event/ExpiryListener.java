package com.sheshbazar.service.event;

import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;

/** Observer pattern: reacts to expiry events published by the scanner. */
public interface ExpiryListener {

    /** A batch crossed one of its seller's alert thresholds (raised once per batch and threshold). */
    default void onThresholdCrossed(Batch batch, long sellerId, AlertThreshold threshold) {
    }

    /** A batch reached its expiry time and must disappear from the marketplace. */
    default void onExpired(Batch batch, long sellerId) {
    }
}
