package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommissionPolicyTest {

    @Test
    void tenPercentOfAnOrderIsTakenFromTheSellersShare() {
        CommissionPolicy p = new CommissionPolicy(new BigDecimal("10"));
        assertEquals(Money.of("18.00"), p.commissionOn(Money.of("180")));
        assertEquals(Money.of("162.00"), p.sellerNet(Money.of("180")));
    }

    @Test
    void roundsHalfUpToThePoisha() {
        CommissionPolicy p = new CommissionPolicy(new BigDecimal("7.5"));
        assertEquals(Money.of("4.05"), p.commissionOn(Money.of("54")));   // 4.05 exactly
        assertEquals(Money.of("1.88"), p.commissionOn(Money.of("25")));   // 1.875 -> 1.88
        assertEquals(Money.of("0.00"), new CommissionPolicy(BigDecimal.ZERO).commissionOn(Money.of("99.99")));
    }

    @Test
    void theRateMustBeBetweenZeroAndThirty() {
        assertThrows(IllegalArgumentException.class, () -> new CommissionPolicy(new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> new CommissionPolicy(new BigDecimal("30.5")));
        assertEquals("30", new CommissionPolicy(new BigDecimal("30.00")).getPercent().toPlainString());
        assertEquals("10", new CommissionPolicy(new BigDecimal("10.0")).getPercent().toPlainString());
    }
}
