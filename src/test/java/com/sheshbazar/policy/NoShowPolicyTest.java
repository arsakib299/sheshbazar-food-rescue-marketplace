package com.sheshbazar.policy;

import com.sheshbazar.model.Customer;
import com.sheshbazar.service.payment.CashOnPickup;
import com.sheshbazar.service.payment.PaymentMethodFactory;
import com.sheshbazar.service.payment.SimulatedOnline;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoShowPolicyTest {

    @Test
    void cashOnPickupIsRevokedExactlyAtTheLimit() {
        NoShowPolicy policy = new NoShowPolicy(3);
        Customer c = new Customer();
        assertFalse(policy.recordNoShow(c));
        assertFalse(policy.recordNoShow(c));
        assertTrue(c.canUseCashOnPickup());
        assertTrue(policy.recordNoShow(c), "third no-show revokes");
        assertFalse(c.canUseCashOnPickup());
        assertFalse(policy.recordNoShow(c), "already revoked: not revoked again");
        assertEquals(4, c.getNoShowCount());
    }

    @Test
    void adminResetRestoresCashOnPickup() {
        NoShowPolicy policy = new NoShowPolicy(1);
        Customer c = new Customer();
        policy.recordNoShow(c);
        assertFalse(c.canUseCashOnPickup());
        c.resetNoShows();
        assertTrue(c.canUseCashOnPickup());
        assertEquals(0, c.getNoShowCount());
    }

    @Test
    void paymentMethodsFollowThePolicy() {
        Customer c = new Customer();
        assertEquals(1, PaymentMethodFactory.availableFor(c).size(), "only Cash on Pickup is offered");
        assertEquals(null, PaymentMethodFactory.forType(com.sheshbazar.model.PaymentType.SIMULATED_ONLINE),
                "simulated online payment is not offered");
        c.revokeCashOnPickup();
        assertFalse(new CashOnPickup().isAvailableFor(c));
        assertTrue(new SimulatedOnline().isAvailableFor(c));
        assertEquals(0, PaymentMethodFactory.availableFor(c).size(), "after repeated no-shows there is no way to pay");
    }

    @Test
    void limitMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new NoShowPolicy(0));
    }

    @Test
    void reportPolicyPausesAtThreshold() {
        ReportPausePolicy policy = new ReportPausePolicy(3);
        assertFalse(policy.shouldPause(2));
        assertTrue(policy.shouldPause(3));
        assertTrue(policy.shouldPause(4));
    }
}
