package com.sheshbazar.service;

import com.sheshbazar.model.Money;
import com.sheshbazar.model.SavingsSummary;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpactServiceTest {

    @Test
    void co2IsAnEstimatePerItemAndSmallNumbersAreHidden() {
        ImpactService.Impact i = ImpactService.of(new SavingsSummary(Money.of("866"), 17, 7), 10, 0, 0);
        assertEquals(43, i.kgCo2e(), "17 x 2.5 kg, rounded");
        assertEquals(10, i.shops());
        assertTrue(i.show());
        assertFalse(ImpactService.of(new SavingsSummary(Money.of("50"), 3, 1), 10, 0, 0).show());
    }

    @Test
    void donatedItemsCountAsRescuedButSaveCustomersNothing() {
        ImpactService.Impact i = ImpactService.of(new SavingsSummary(Money.of("50"), 3, 1), 10, 8, 0);
        assertEquals(11, i.items());
        assertEquals(8, i.donated());
        assertEquals(Money.of("50"), i.saved());
        assertTrue(i.show());
    }

    @Test
    void greenhouseGasIsEstimatedForFoodOnly() {
        assertEquals(25, ImpactService.of(new SavingsSummary(Money.of("500"), 14, 7), 10, 0, 4).kgCo2e(), "14 items, 4 of them soap");
    }
}
