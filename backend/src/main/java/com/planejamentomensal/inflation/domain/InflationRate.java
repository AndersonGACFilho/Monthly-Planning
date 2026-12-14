package com.planejamentomensal.inflation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Objects;

/**
 * IPCA change of one calendar month, as published by IBGE (RN-32).
 *
 * <p>The rate is kept in hundredths of a percent, so no floating point is stored (RNF-01).</p>
 *
 * @since 1.0
 */
@Entity
@Table(name = "inflation_rate")
public class InflationRate {

    @Id
    @Column(name = "period")
    private String month;

    @Column(name = "rate_hundredths", nullable = false)
    private long rateHundredths;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    /**
     * For JPA.
     */
    protected InflationRate() {
    }

    /**
     * Creates the rate of a month.
     *
     * @param month     calendar month
     * @param percent   monthly change in percent, such as {@code 0.39}; at most two decimals
     * @param fetchedAt when it was fetched
     * @throws ArithmeticException if {@code percent} has more than two decimals
     */
    public InflationRate(YearMonth month, BigDecimal percent, Instant fetchedAt) {
        this.month = Objects.requireNonNull(month, "month").toString();
        update(percent, fetchedAt);
    }

    /**
     * Replaces the rate with a newer reading of the same month.
     *
     * @param percent   monthly change in percent; at most two decimals
     * @param fetchedAt when it was fetched
     * @throws ArithmeticException if {@code percent} has more than two decimals
     */
    public void update(BigDecimal percent, Instant fetchedAt) {
        this.rateHundredths = percent.movePointRight(2).longValueExact();
        this.fetchedAt = Objects.requireNonNull(fetchedAt, "fetchedAt");
    }

    /**
     * Returns the month.
     *
     * @return calendar month
     */
    public YearMonth month() {
        return YearMonth.parse(month);
    }

    /**
     * Returns the monthly change.
     *
     * @return change in percent, such as {@code 0.39}
     */
    public BigDecimal percent() {
        return BigDecimal.valueOf(rateHundredths, 2);
    }

    /**
     * Returns when the rate was fetched.
     *
     * @return fetch time
     */
    public Instant fetchedAt() {
        return fetchedAt;
    }
}
