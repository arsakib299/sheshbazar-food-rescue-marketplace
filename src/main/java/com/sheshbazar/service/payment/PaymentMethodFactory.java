package com.sheshbazar.service.payment;

import com.sheshbazar.model.Customer;
import com.sheshbazar.model.PaymentType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Factory pattern: resolves a {@link PaymentMethod} from the type chosen at checkout. Only methods that move real
 * money are offered: customers pay the shop at pickup. {@link SimulatedOnline} stays in the code as the place where
 * a real gateway (e.g. bKash) will plug in, but is not offered, because a simulated "paid" order would let a shop
 * hand over food without being paid.
 */
public final class PaymentMethodFactory {
    private static final Map<PaymentType, PaymentMethod> METHODS = new EnumMap<>(PaymentType.class);

    static {
        METHODS.put(PaymentType.CASH_ON_PICKUP, new CashOnPickup());
    }

    private PaymentMethodFactory() {
    }

    public static PaymentMethod forType(PaymentType type) {
        return METHODS.get(type);
    }

    public static List<PaymentMethod> availableFor(Customer customer) {
        return METHODS.values().stream().filter(m -> m.isAvailableFor(customer)).toList();
    }
}
