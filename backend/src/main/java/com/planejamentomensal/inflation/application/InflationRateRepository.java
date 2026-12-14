package com.planejamentomensal.inflation.application;

import com.planejamentomensal.inflation.domain.InflationRate;
import java.util.List;
import java.util.Optional;

/**
 * Storage port of IPCA rates (SOL-04).
 *
 * @since 1.0
 */
public interface InflationRateRepository {

    /**
     * Lists every stored rate.
     *
     * @return rates
     */
    List<InflationRate> findAll();

    /**
     * Finds the rate of a month.
     *
     * @param month month as {@code yyyy-MM}
     * @return the rate, or empty
     */
    Optional<InflationRate> findById(String month);

    /**
     * Stores a rate.
     *
     * @param rate rate
     * @return the stored rate
     */
    InflationRate save(InflationRate rate);
}
