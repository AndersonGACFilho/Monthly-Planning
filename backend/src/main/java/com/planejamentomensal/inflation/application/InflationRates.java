package com.planejamentomensal.inflation.application;

import com.planejamentomensal.inflation.domain.InflationIndex;
import com.planejamentomensal.inflation.domain.InflationRate;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the stored IPCA for other modules (SOL-06, RN-32).
 *
 * @since 1.0
 */
@Service
@Transactional(readOnly = true)
public class InflationRates {

    private final InflationRateRepository rates;

    /**
     * Creates the query service.
     *
     * @param rates rate storage
     */
    public InflationRates(InflationRateRepository rates) {
        this.rates = rates;
    }

    /**
     * Returns, for each month, how much prices grew after it up to the last known rate (RN-32).
     *
     * @param months months whose prices are the base
     * @return growth factor by month, {@code 1} when no later rate is known
     * @see InflationIndex#factorAfter(YearMonth)
     */
    public Map<YearMonth, BigDecimal> factorsAfter(Collection<YearMonth> months) {
        InflationIndex index = InflationIndex.of(rates.findAll().stream()
                .collect(Collectors.toMap(InflationRate::month, InflationRate::percent)));
        return months.stream().distinct().collect(Collectors.toMap(Function.identity(), index::factorAfter));
    }

}
