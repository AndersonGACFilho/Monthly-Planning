package com.planejamentomensal.summary.domain;

import com.planejamentomensal.shared.domain.BillingPeriod;
import com.planejamentomensal.shared.domain.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * How the average spending of a category is corrected into an estimate (RN-32).
 *
 * @since 1.0
 */
public sealed interface InflationAdjustment {

    /**
     * Averages the spending of the given periods and corrects it.
     *
     * @param spentByPeriod spending of the category in each period that counts; not empty
     * @return the corrected average
     */
    Money average(Map<BillingPeriod, Money> spentByPeriod);

    /**
     * Corrects each period by how much prices grew after it, then averages (IPCA mode).
     *
     * @param factorAfter growth factor of prices after each period; a missing period counts as {@code 1}
     */
    record Ipca(Map<BillingPeriod, BigDecimal> factorAfter) implements InflationAdjustment {

        @Override
        public Money average(Map<BillingPeriod, Money> spentByPeriod) {
            BigDecimal total = spentByPeriod.entrySet().stream()
                    .map(e -> e.getValue().amount().multiply(factorAfter.getOrDefault(e.getKey(), BigDecimal.ONE)))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return divide(total, spentByPeriod.size());
        }
    }

    /**
     * Adds a percentage to the plain average.
     *
     * @param percent percentage added, such as {@code 4.5}
     */
    record Percent(BigDecimal percent) implements InflationAdjustment {

        @Override
        public Money average(Map<BillingPeriod, Money> spentByPeriod) {
            Money average = plainAverage(spentByPeriod);
            return average.plus(average.percent(percent));
        }
    }

    /**
     * Adds an amount to the plain average.
     *
     * @param amount amount added
     */
    record Amount(Money amount) implements InflationAdjustment {

        @Override
        public Money average(Map<BillingPeriod, Money> spentByPeriod) {
            return plainAverage(spentByPeriod).plus(amount);
        }
    }

    private static Money plainAverage(Map<BillingPeriod, Money> spentByPeriod) {
        BigDecimal total = spentByPeriod.values().stream().map(Money::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return divide(total, spentByPeriod.size());
    }

    private static Money divide(BigDecimal total, int periods) {
        return Money.of(total.divide(BigDecimal.valueOf(periods), 2, RoundingMode.HALF_EVEN));
    }
}
