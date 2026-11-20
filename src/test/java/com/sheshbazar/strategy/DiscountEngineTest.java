package com.sheshbazar.strategy;

import com.sheshbazar.model.DiscountType;
import com.sheshbazar.model.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscountEngineTest {
    private final DiscountEngine engine = new DiscountEngine();

    @ParameterizedTest(name = "{0}h left -> {1}%")
    @CsvSource({"100, 0", "72, 10", "60, 10", "48, 20", "30, 20", "24, 30", "13, 30", "12, 40", "7, 40", "6, 50", "1, 50", "0, 50"})
    void timeLadderFollowsTheSpecification(long hoursLeft, int expectedPercent) {
        assertEquals(expectedPercent, new TimeLadderDiscount(Duration.ofHours(hoursLeft)).getPercent());
    }

    @Test
    void ladderBoundaryIsInclusive() {
        assertEquals(10, new TimeLadderDiscount(Duration.ofHours(72)).getPercent());
        assertEquals(0, new TimeLadderDiscount(Duration.ofHours(72).plusMinutes(1)).getPercent());
    }

    @Test
    void stockPressureAddsTenPointsOnlyWhenMostOfTheBatchIsUnsold() {
        DiscountEngine.Suggestion full = engine.suggest(Duration.ofHours(20), 10, 10);
        assertEquals(40, full.percent());
        assertTrue(full.stockPressureApplied());
        DiscountEngine.Suggestion half = engine.suggest(Duration.ofHours(20), 5, 10);
        assertEquals(30, half.percent());
        assertFalse(half.stockPressureApplied());
    }

    @Test
    void stockPressureNeverCreatesASuggestionWhenTimeLadderSaysNone() {
        DiscountEngine.Suggestion s = engine.suggest(Duration.ofDays(10), 10, 10);
        assertFalse(s.isPresent());
        assertEquals(0, s.percent());
    }

    @Test
    void suggestionIsCappedAtSixtyPercent() {
        assertEquals(TimeLadderDiscount.MAX_SUGGESTED, engine.suggest(Duration.ofHours(2), 10, 10).percent());
    }

    @Test
    void percentageStrategy() {
        assertEquals(Money.of(70), new PercentageDiscount(30).apply(Money.of(100)));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscount(0));
        assertThrows(IllegalArgumentException.class, () -> new PercentageDiscount(91));
    }

    @Test
    void fixedAmountStrategyNeverGoesNegative() {
        assertEquals(Money.of(85), new FixedAmountDiscount(Money.of(15)).apply(Money.of(100)));
        assertEquals(Money.ZERO, new FixedAmountDiscount(Money.of(150)).apply(Money.of(100)));
        assertThrows(IllegalArgumentException.class, () -> new FixedAmountDiscount(Money.ZERO));
    }

    @Test
    void noDiscountKeepsRegularPrice() {
        assertEquals(Money.of(100), NoDiscount.INSTANCE.apply(Money.of(100)));
    }

    @Test
    void floorIsNeverCrossedByAnyStrategy() {
        Money original = Money.of(200);
        Money floor = Money.of(120);
        DiscountStrategy[] strategies = {
                new PercentageDiscount(90), new FixedAmountDiscount(Money.of(199)),
                new TimeLadderDiscount(Duration.ofHours(1), 1.0), new PercentageDiscount(10)};
        for (DiscountStrategy s : strategies) {
            DiscountEngine.PriceQuote q = engine.quote(original, floor, s);
            assertFalse(q.finalPrice().isLessThan(floor), s.getClass().getSimpleName());
        }
        DiscountEngine.PriceQuote clamped = engine.quote(original, floor, new PercentageDiscount(60));
        assertEquals(floor, clamped.finalPrice());
        assertTrue(clamped.floorApplied());
        assertEquals(40, clamped.effectivePercent());
    }

    @Test
    void quoteShowsEarningsPreview() {
        DiscountEngine.PriceQuote q = engine.quote(Money.of(60), Money.of(30), new PercentageDiscount(30));
        assertEquals(Money.of(42), q.getEarningsPerUnit());
        assertEquals(Money.of(420), q.earningsFor(10));
        assertFalse(q.floorApplied());
    }

    @Test
    void factoryRebuildsStoredStrategies() {
        assertSame(NoDiscount.INSTANCE, DiscountEngine.strategyFor(DiscountType.NONE, BigDecimal.ZERO));
        assertInstanceOf(PercentageDiscount.class, DiscountEngine.strategyFor(DiscountType.PERCENT, BigDecimal.valueOf(25)));
        DiscountStrategy fixed = DiscountEngine.strategyFor(DiscountType.FIXED, new BigDecimal("12.50"));
        assertEquals(Money.of("87.50"), fixed.apply(Money.of(100)));
    }
}
