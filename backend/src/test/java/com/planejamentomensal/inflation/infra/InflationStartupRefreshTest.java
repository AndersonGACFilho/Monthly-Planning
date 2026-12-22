package com.planejamentomensal.inflation.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.planejamentomensal.inflation.application.InflationRateRepository;
import com.planejamentomensal.inflation.application.InflationRateSource;
import com.planejamentomensal.inflation.application.InflationSourceUnavailableException;
import com.planejamentomensal.inflation.application.MonthlyRate;
import com.planejamentomensal.inflation.application.RefreshInflationUseCase;
import com.planejamentomensal.inflation.domain.InflationRate;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InflationStartupRefreshTest {

    /** Storage with nothing stored that counts the calls made after the fetch. */
    private static final class EmptyRates implements InflationRateRepository {
        private volatile int reads;

        @Override
        public List<InflationRate> findAll() {
            reads++;
            return List.of();
        }

        @Override
        public Optional<InflationRate> findById(String month) {
            return Optional.empty();
        }

        @Override
        public InflationRate save(InflationRate rate) {
            return rate;
        }
    }

    /** Source that hangs, like a slow network, until its thread is interrupted. */
    private static final class HangingSource implements InflationRateSource {
        private final CountDownLatch asked = new CountDownLatch(1);
        private final CountDownLatch released = new CountDownLatch(1);

        @Override
        public List<MonthlyRate> fetch(YearMonth from, YearMonth to) {
            asked.countDown();
            try {
                released.await();
                return List.of();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new InflationSourceUnavailableException("interrupted", e);
            }
        }
    }

    @Test
    @DisplayName("RN-32, POR-11: closing the app interrupts the fetch and waits for it to end")
    void stopWaitsForTheFetch() throws InterruptedException {
        // Given a fetch hanging on the network
        EmptyRates rates = new EmptyRates();
        HangingSource source = new HangingSource();
        InflationStartupRefresh startup = new InflationStartupRefresh(
                new RefreshInflationUseCase(rates, source, Clock.systemUTC()), true);
        startup.start();
        assertThat(source.asked.await(5, TimeUnit.SECONDS)).isTrue();
        // When the app closes
        startup.stop();
        // Then the fetch ended before stop returned, the status read included
        assertThat(startup.isRunning()).isFalse();
        assertThat(rates.reads).isEqualTo(2);
    }

    @Test
    @DisplayName("RN-32: with the start-up fetch turned off nothing runs")
    void disabled() {
        EmptyRates rates = new EmptyRates();
        InflationStartupRefresh startup = new InflationStartupRefresh(
                new RefreshInflationUseCase(rates, new HangingSource(), Clock.systemUTC()), false);
        startup.start();
        assertThat(startup.isRunning()).isFalse();
        startup.stop();
        assertThat(rates.reads).isZero();
    }
}
