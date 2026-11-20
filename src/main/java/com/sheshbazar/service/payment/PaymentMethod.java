package com.sheshbazar.service.payment;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.Order;
import com.sheshbazar.model.PaymentType;

import java.time.Instant;

/** Interface + Polymorphism: a way to pay for a held order. */
public interface PaymentMethod {

    PaymentType getType();

    boolean isAvailableFor(Customer customer);

    /** Processes payment for the order and returns the resulting payment state. */
    PaymentResult process(Order order, Instant now);
}
