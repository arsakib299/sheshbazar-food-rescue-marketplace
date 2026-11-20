package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: listing visibility life-cycle. */
public enum ListingStatus implements StatusState<ListingStatus> {
    ACTIVE, PAUSED, EXPIRED, REMOVED;

    @Override
    public Set<ListingStatus> allowedNext() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(PAUSED, EXPIRED, REMOVED);
            case PAUSED -> EnumSet.of(ACTIVE, EXPIRED, REMOVED);
            case EXPIRED, REMOVED -> EnumSet.noneOf(ListingStatus.class);
        };
    }
}
