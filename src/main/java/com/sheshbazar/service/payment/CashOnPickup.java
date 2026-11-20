package com.sheshbazar.service.payment;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.PaymentStatus;
import com.sheshbazar.model.PaymentType;

import java.time.Instant;

/** Polymorphism: pay in cash at the shop. Unavailable to customers who lost it through the no-show policy. */
public class CashOnPickup implements PaymentMethod {

    @Override
    public PaymentType getType() {
        return PaymentType.CASH_ON_PICKUP;
    }

    @Override
    public boolean isAvailableFor(Customer customer) {
        return customer.canUseCashOnPickup();
    }

    @Override
    public PaymentResult process(Order order, Instant now) {
        return new PaymentResult(PaymentStatus.DUE_AT_PICKUP, null);
    }
}
