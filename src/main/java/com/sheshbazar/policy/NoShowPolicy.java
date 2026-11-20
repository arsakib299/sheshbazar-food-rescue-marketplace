package com.sheshbazar.policy;

import com.sheshbazar.model.Customer;

/** Business policy: after {@code limit} no-shows a customer loses Cash on Pickup until an admin resets it. */
public class NoShowPolicy {
    private final int limit;

    public NoShowPolicy(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be at least 1");
        }
        this.limit = limit;
    }

    /** Records a no-show; returns true if Cash on Pickup was revoked by this call. */
    public boolean recordNoShow(Customer customer) {
        customer.recordNoShow();
        if (customer.canUseCashOnPickup() && customer.getNoShowCount() >= limit) {
            customer.revokeCashOnPickup();
            return true;
        }
        return false;
    }

    public int getLimit() {
        return limit;
    }
}
