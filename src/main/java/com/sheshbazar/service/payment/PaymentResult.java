package com.sheshbazar.service.payment;

import com.sheshbazar.model.PaymentStatus;

/** Immutable outcome of a payment attempt. */
public record PaymentResult(PaymentStatus status, String reference) {
}
