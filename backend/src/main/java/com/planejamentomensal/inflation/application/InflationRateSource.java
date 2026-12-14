package com.planejamentomensal.inflation.application;

import java.time.YearMonth;
import java.util.List;

/**
 * Port to the publisher of the monthly IPCA (RN-32).
 *
 * @since 1.0
 */
public interface InflationRateSource {

    /**
     * Fetches the rates published between two months; months not yet published are left out.
     *
     * @param from first month, inclusive
     * @param to   last month, inclusive
     * @return published rates, oldest first
     * @throws InflationSourceUnavailableException if the source cannot be reached or answers something unexpected
     */
    List<MonthlyRate> fetch(YearMonth from, YearMonth to);
}
