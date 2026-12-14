package com.planejamentomensal.inflation.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.planejamentomensal.inflation.domain.InflationRate;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RefreshInflationUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final YearMonth DEC = YearMonth.of(2026, 12);

    /** In-memory storage. */
    private static final class MemoryRates implements InflationRateRepository {
        private final Map<String, InflationRate> rows = new TreeMap<>();

        @Override
        public List<InflationRate> findAll() {
            return List.copyOf(rows.values());
        }

        @Override
        public Optional<InflationRate> findById(String month) {
            return Optional.ofNullable(rows.get(month));
        }

        @Override
        public InflationRate save(InflationRate rate) {
            rows.put(rate.month().toString(), rate);
            return rate;
        }
    }

    /** Source that answers the given rates and records the asked ranges. */
    private static final class FakeSource implements InflationRateSource {
        private final List<MonthlyRate> answer;
        private final List<YearMonth[]> asked = new ArrayList<>();
        private boolean down;

        FakeSource(List<MonthlyRate> answer) {
            this.answer = answer;
        }

        @Override
        public List<MonthlyRate> fetch(YearMonth from, YearMonth to) {
            asked.add(new YearMonth[] {from, to});
            if (down) {
                throw new InflationSourceUnavailableException("offline", new RuntimeException());
            }
            return answer.stream().filter(r -> !r.month().isBefore(from) && !r.month().isAfter(to)).toList();
        }
    }

    private static MonthlyRate rate(int month, String percent) {
        return new MonthlyRate(YearMonth.of(2026, month), new BigDecimal(percent));
    }

    @Test
    @DisplayName("RN-32: the first refresh fetches the last 36 months and stores what was published")
    void firstRefresh() {
        // Given nothing stored
        MemoryRates rates = new MemoryRates();
        FakeSource source = new FakeSource(List.of(rate(10, "0.14"), rate(11, "0.36")));
        RefreshInflationUseCase useCase = new RefreshInflationUseCase(rates, source, CLOCK);
        // When
        InflationStatus status = useCase.refresh();
        // Then
        assertThat(source.asked.getFirst()).containsExactly(DEC.minusMonths(36), DEC);
        assertThat(rates.findAll()).hasSize(2);
        assertThat(status.latestMonth()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(status.fetchedAt()).isEqualTo(NOW);
        assertThat(status.lastFetchFailed()).isFalse();
    }

    @Test
    @DisplayName("RN-32: later refreshes fetch only the months after the last stored one")
    void incrementalRefresh() {
        // Given October is stored
        MemoryRates rates = new MemoryRates();
        rates.save(new InflationRate(YearMonth.of(2026, 10), new BigDecimal("0.14"), NOW.minusSeconds(3600)));
        FakeSource source = new FakeSource(List.of(rate(11, "0.36")));
        // When
        new RefreshInflationUseCase(rates, source, CLOCK).refresh();
        // Then
        assertThat(source.asked.getFirst()).containsExactly(YearMonth.of(2026, 11), DEC);
        assertThat(rates.findById("2026-11")).map(InflationRate::percent).hasValueSatisfying(
                p -> assertThat(p).isEqualByComparingTo("0.36"));
    }

    @Test
    @DisplayName("RN-32: nothing is fetched when the current month is already stored")
    void upToDate() {
        MemoryRates rates = new MemoryRates();
        rates.save(new InflationRate(DEC, new BigDecimal("0.30"), NOW));
        FakeSource source = new FakeSource(List.of());
        InflationStatus status = new RefreshInflationUseCase(rates, source, CLOCK).refresh();
        assertThat(source.asked).isEmpty();
        assertThat(status.latestMonth()).isEqualTo(DEC);
    }

    @Test
    @DisplayName("RN-32, RNF-06: without internet the stored rates stay and the failure is reported")
    void offline() {
        // Given a stored rate and a source that cannot be reached
        MemoryRates rates = new MemoryRates();
        rates.save(new InflationRate(YearMonth.of(2026, 10), new BigDecimal("0.14"), NOW));
        FakeSource source = new FakeSource(List.of());
        source.down = true;
        RefreshInflationUseCase useCase = new RefreshInflationUseCase(rates, source, CLOCK);
        // When
        InflationStatus status = useCase.refresh();
        // Then
        assertThat(status.lastFetchFailed()).isTrue();
        assertThat(status.latestMonth()).isEqualTo(YearMonth.of(2026, 10));
        assertThat(useCase.status().lastFetchFailed()).isTrue();
        // And a later successful attempt clears the failure
        source.down = false;
        assertThat(useCase.refresh().lastFetchFailed()).isFalse();
    }

    @Test
    @DisplayName("RN-32: the status without any stored rate has no month")
    void emptyStatus() {
        InflationStatus status = new RefreshInflationUseCase(new MemoryRates(), new FakeSource(List.of()), CLOCK).status();
        assertThat(status.latestMonth()).isNull();
        assertThat(status.fetchedAt()).isNull();
    }
}
