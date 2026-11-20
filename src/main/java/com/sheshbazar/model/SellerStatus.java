package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: seller verification life-cycle. */
public enum SellerStatus implements StatusState<SellerStatus> {
    PENDING, VERIFIED, REJECTED, SUSPENDED;

    @Override
    public Set<SellerStatus> allowedNext() {
        return switch (this) {
            case PENDING -> EnumSet.of(VERIFIED, REJECTED);
            case VERIFIED -> EnumSet.of(SUSPENDED);
            case SUSPENDED -> EnumSet.of(VERIFIED);
            case REJECTED -> EnumSet.of(PENDING);
        };
    }
}
