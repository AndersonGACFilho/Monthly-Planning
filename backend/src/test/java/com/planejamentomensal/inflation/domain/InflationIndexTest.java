package com.planejamentomensal.inflation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InflationIndexTest {

    private static final YearMonth AUG = YearMonth.of(2026, 8);
    private static final YearMonth SEP = YearMonth.of(2026, 9);
    private static final YearMonth OCT = YearMonth.of(2026, 10);
    private static final YearMonth NOV = YearMonth.of(2026, 11);

    @Test
    @DisplayName("RN-32: prices after a month grow by the product of every later monthly rate")
    void accumulatesLaterRates() {
        // Given rates of 1% in October and 2% in November
        InflationIndex index = InflationIndex.of(Map.of(OCT, new BigDecimal("1.00"), NOV, new BigDecimal("2.00")));
        // When / Then
        assertThat(index.factorAfter(SEP)).isEqualByComparingTo("1.0302");
        assertThat(index.factorAfter(OCT)).isEqualByComparingTo("1.02");
        assertThat(index.factorAfter(NOV)).isEqualByComparingTo("1");
        assertThat(index.latest()).contains(NOV);
    }

    @Test
    @DisplayName("RN-32: months without a known rate count as no change")
    void missingMonthsCountAsNoChange() {
        // Given only September is known and October is not
        InflationIndex index = InflationIndex.of(Map.of(SEP, new BigDecimal("-0.50"), NOV, new BigDecimal("0.40")));
        // Then
        assertThat(index.factorAfter(AUG)).isEqualByComparingTo("0.99898");
        assertThat(InflationIndex.of(Map.of()).factorAfter(AUG)).isEqualByComparingTo("1");
        assertThat(InflationIndex.of(Map.of()).latest()).isEmpty();
    }

    @Test
    @DisplayName("RN-32, RNF-01: a rate is kept in hundredths of a percent and replaced by a newer reading")
    void rateKeepsTwoDecimals() {
        Instant first = Instant.parse("2026-12-10T10:00:00Z");
        InflationRate rate = new InflationRate(NOV, new BigDecimal("0.36"), first);
        assertThat(rate.month()).isEqualTo(NOV);
        assertThat(rate.percent()).isEqualByComparingTo("0.36");
        assertThat(rate.fetchedAt()).isEqualTo(first);

        Instant later = first.plusSeconds(60);
        rate.update(new BigDecimal("0.4"), later);
        assertThat(rate.percent()).isEqualByComparingTo("0.40");
        assertThat(rate.fetchedAt()).isEqualTo(later);
        assertThatThrownBy(() -> rate.update(new BigDecimal("0.123"), later)).isInstanceOf(ArithmeticException.class);
    }
}
