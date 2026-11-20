package com.sheshbazar.service.payment;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.PaymentStatus;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.util.SecureCodes;

import java.time.Instant;

/** Polymorphism: a simulated online payment (stands in for bKash/Nagad); always succeeds and returns a reference. */
public class SimulatedOnline implements PaymentMethod {

    @Override
    public PaymentType getType() {
        return PaymentType.SIMULATED_ONLINE;
    }

    @Override
    public boolean isAvailableFor(Customer customer) {
        return true;
    }

    @Override
    public PaymentResult process(Order order, Instant now) {
        return new PaymentResult(PaymentStatus.PAID, "SIM-" + SecureCodes.token(5).toUpperCase());
    }
}
