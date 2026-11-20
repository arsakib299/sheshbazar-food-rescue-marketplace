package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.Set;

/** State pattern: order life-cycle from reservation hold to pickup. */
public enum OrderStatus implements StatusState<OrderStatus> {
    HELD, CONFIRMED, COMPLETED, CANCELLED, EXPIRED, NO_SHOW;

    @Override
    public Set<OrderStatus> allowedNext() {
        return switch (this) {
            case HELD -> EnumSet.of(CONFIRMED, CANCELLED, EXPIRED);
            case CONFIRMED -> EnumSet.of(COMPLETED, CANCELLED, NO_SHOW);
            case COMPLETED, CANCELLED, EXPIRED, NO_SHOW -> EnumSet.noneOf(OrderStatus.class);
        };
    }

    /** True while the order still holds stock. */
    public boolean isOpen() {
        return this == HELD || this == CONFIRMED;
    }
}
