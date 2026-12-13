package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: a donation from the seller's offer to the partner's collection. */
public enum DonationStatus implements StatusState<DonationStatus> {
    OFFERED, ACCEPTED, COLLECTED, DECLINED, CANCELLED, EXPIRED, MISSED;

    @Override
    public Set<DonationStatus> allowedNext() {
        return switch (this) {
            case OFFERED -> EnumSet.of(ACCEPTED, DECLINED, CANCELLED, EXPIRED);
            case ACCEPTED -> EnumSet.of(COLLECTED, CANCELLED, MISSED);
            case COLLECTED, DECLINED, CANCELLED, EXPIRED, MISSED -> EnumSet.noneOf(DonationStatus.class);
        };
    }

    /** True while the donation still holds stock and can end without being collected. */
    public boolean isOpen() {
        return this == OFFERED || this == ACCEPTED;
    }
}
