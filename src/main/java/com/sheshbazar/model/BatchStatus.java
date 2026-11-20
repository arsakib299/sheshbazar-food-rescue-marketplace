package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: batch life-cycle. Sold-out is derived from quantity == 0, not stored. */
public enum BatchStatus implements StatusState<BatchStatus> {
    ACTIVE, PAUSED, EXPIRED, REMOVED;

    @Override
    public Set<BatchStatus> allowedNext() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(PAUSED, EXPIRED, REMOVED);
            case PAUSED -> EnumSet.of(ACTIVE, EXPIRED, REMOVED);
            case EXPIRED, REMOVED -> EnumSet.noneOf(BatchStatus.class);
        };
    }
}
