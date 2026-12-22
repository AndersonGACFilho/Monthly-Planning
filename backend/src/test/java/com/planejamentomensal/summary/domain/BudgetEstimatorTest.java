package com.planejamentomensal.summary.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.planejamentomensal.shared.domain.BillingPeriod;
import com.planejamentomensal.shared.domain.Money;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BudgetEstimatorTest {

    private static final long FOOD = 1L;
    private static final long TRANSPORT = 2L;
    private static final BillingPeriod AUG = BillingPeriod.of(2026, 8);
    private static final BillingPeriod SEP = BillingPeriod.of(2026, 9);
    private static final BillingPeriod OCT = BillingPeriod.of(2026, 10);
    private static final InflationAdjustment NONE = new InflationAdjustment.Percent(BigDecimal.ZERO);

    private static Money m(String amount) {
        return Money.of(amount);
    }

    private static Map<BillingPeriod, Map<Long, Money>> history() {
        Map<BillingPeriod, Map<Long, Money>> history = new LinkedHashMap<>();
        history.put(AUG, Map.of());
        history.put(SEP, Map.of(FOOD, m("900.00"), TRANSPORT, m("100.00")));
        history.put(OCT, Map.of(FOOD, m("1100.00")));
        return history;
    }

    @Test
    @DisplayName("RN-31: the estimate averages the past periods with expenses; a period without the category counts as zero")
    void averagesPeriodsWithExpenses() {
        // Given August had no expense at all and October had none in transport
        // When
        var food = BudgetEstimator.estimate(history(), FOOD, NONE);
        var transport = BudgetEstimator.estimate(history(), TRANSPORT, NONE);
        // Then August is left out and October counts as zero for transport
        assertThat(food).contains(m("1000.00"));
        assertThat(transport).contains(m("50.00"));
    }

    @Test
    @DisplayName("RN-31: no estimate without past expenses or when the average is zero")
    void noEstimateWithoutHistory() {
        assertThat(BudgetEstimator.estimate(Map.of(AUG, Map.of()), FOOD, NONE)).isEmpty();
        assertThat(BudgetEstimator.estimate(history(), 9L, NONE)).isEmpty();
    }

    @Test
    @DisplayName("RN-32: the percentage mode adds the percentage to the average")
    void percentMode() {
        var estimate = BudgetEstimator.estimate(history(), FOOD, new InflationAdjustment.Percent(new BigDecimal("4.5")));
        assertThat(estimate).contains(m("1045.00"));
    }

    @Test
    @DisplayName("RN-32: the amount mode adds the amount to the average")
    void amountMode() {
        var estimate = BudgetEstimator.estimate(history(), FOOD, new InflationAdjustment.Amount(m("20.00")));
        assertThat(estimate).contains(m("1020.00"));
    }

    @Test
    @DisplayName("RN-32: the IPCA mode corrects each period by how much prices grew after it before averaging")
    void ipcaMode() {
        // Given prices grew 2% after September and 1% after October
        var ipca = new InflationAdjustment.Ipca(Map.of(SEP, new BigDecimal("1.02"), OCT, new BigDecimal("1.01")));
        // When
        var estimate = BudgetEstimator.estimate(history(), FOOD, ipca);
        // Then (900 × 1.02 + 1100 × 1.01) ÷ 2 = (918 + 1111) ÷ 2
        assertThat(estimate).contains(m("1014.50"));
    }

    @Test
    @DisplayName("RN-32: a period without a known IPCA factor is not corrected")
    void ipcaWithoutFactor() {
        var estimate = BudgetEstimator.estimate(history(), FOOD, new InflationAdjustment.Ipca(Map.of()));
        assertThat(estimate).contains(m("1000.00"));
    }
}
