package com.sheshbazar.model;

import java.time.Duration;

/** Human-facing freshness bucket of a batch, derived from the remaining time. */
public enum ExpiryState {
    FRESH, SOON, CRITICAL, STOP_SELLING, EXPIRED;

    /** Badge colour used by the views (CSS class suffix). */
    public String getTone() {
        return switch (this) {
            case FRESH -> "success";
            case SOON -> "warning";
            case CRITICAL, STOP_SELLING, EXPIRED -> "danger";
        };
    }

    public static ExpiryState of(Duration remaining, Duration stopSellingBuffer) {
        if (remaining.isZero() || remaining.isNegative()) {
            return EXPIRED;
        }
        if (remaining.compareTo(stopSellingBuffer) <= 0) {
            return STOP_SELLING;
        }
        if (remaining.compareTo(Duration.ofHours(6)) <= 0) {
            return CRITICAL;
        }
        if (remaining.compareTo(Duration.ofHours(24)) <= 0) {
            return SOON;
        }
        return FRESH;
    }
}
