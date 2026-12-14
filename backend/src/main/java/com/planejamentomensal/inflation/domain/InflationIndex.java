package com.planejamentomensal.inflation.domain;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.YearMonth;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Accumulated IPCA over the known monthly rates (RN-32).
 *
 * <p>Months without a rate, not yet published or never fetched, count as no change.</p>
 *
 * @since 1.0
 */
public final class InflationIndex {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final NavigableMap<YearMonth, BigDecimal> percentByMonth;

    private InflationIndex(NavigableMap<YearMonth, BigDecimal> percentByMonth) {
        this.percentByMonth = percentByMonth;
    }

    /**
     * Builds the index from monthly rates.
     *
     * @param percentByMonth monthly change in percent by calendar month
     * @return the index
     */
    public static InflationIndex of(Map<YearMonth, BigDecimal> percentByMonth) {
        return new InflationIndex(new TreeMap<>(percentByMonth));
    }

    /**
     * Returns the last month with a known rate.
     *
     * @return last month, or empty when no rate is known
     */
    public Optional<YearMonth> latest() {
        return percentByMonth.isEmpty() ? Optional.empty() : Optional.of(percentByMonth.lastKey());
    }

    /**
     * Returns how much prices grew after a month: the product of {@code 1 + rate} of every known month after it.
     *
     * @param month month whose prices are the base
     * @return growth factor, {@code 1} when no later rate is known
     */
    public BigDecimal factorAfter(YearMonth month) {
        BigDecimal factor = BigDecimal.ONE;
        for (BigDecimal percent : percentByMonth.tailMap(month, false).values()) {
            factor = factor.multiply(BigDecimal.ONE.add(percent.divide(HUNDRED, MathContext.DECIMAL64)),
                    MathContext.DECIMAL64);
        }
        return factor;
    }
}
