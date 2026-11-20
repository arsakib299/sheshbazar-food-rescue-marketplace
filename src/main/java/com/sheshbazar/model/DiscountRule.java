package com.sheshbazar.model;

import java.math.BigDecimal;
import java.time.Instant;

/** History entry of a seller's discount decision (the system never changes prices on its own). */
public record DiscountRule(long id, long listingId, DiscountDecision decision, Integer suggestedPercent,
                           DiscountType type, BigDecimal value, long decidedBy, Instant decidedAt) {

    public DiscountDecision getDecision() {
        return decision;
    }

    public Integer getSuggestedPercent() {
        return suggestedPercent;
    }

    public DiscountType getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
