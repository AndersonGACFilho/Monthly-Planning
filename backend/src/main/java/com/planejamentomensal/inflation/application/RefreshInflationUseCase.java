package com.planejamentomensal.inflation.application;

import com.planejamentomensal.inflation.domain.InflationRate;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Brings the stored IPCA up to date from its publisher (RN-32).
 *
 * <p>Only the months after the last stored one are fetched; on the first run, the last {@value #FIRST_FETCH_MONTHS}
 * months. A source that cannot be reached leaves the stored rates as they are and is only logged, so the app keeps
 * working without internet (RNF-06).</p>
 *
 * @since 1.0
 */
@Service
public class RefreshInflationUseCase {

    /** Months fetched when no rate is stored yet. */
    static final int FIRST_FETCH_MONTHS = 36;

    private static final Logger LOG = LoggerFactory.getLogger(RefreshInflationUseCase.class);

    private final InflationRateRepository rates;
    private final InflationRateSource source;
    private final Clock clock;
    private volatile boolean lastFetchFailed;

    /**
     * Creates the use case.
     *
     * @param rates  rate storage
     * @param source IPCA publisher
     * @param clock  clock for the current month and the fetch time
     */
    public RefreshInflationUseCase(InflationRateRepository rates, InflationRateSource source, Clock clock) {
        this.rates = rates;
        this.source = source;
        this.clock = clock;
    }

    /**
     * Fetches and stores the rates published since the last stored month.
     *
     * @return what is known after the attempt
     */
    public InflationStatus refresh() {
        YearMonth current = YearMonth.now(clock);
        YearMonth from = latest().map(rate -> rate.month().plusMonths(1))
                .orElse(current.minusMonths(FIRST_FETCH_MONTHS));
        if (!from.isAfter(current)) {
            fetch(from, current);
        }
        return status();
    }

    /**
     * Returns what is known about the IPCA without fetching.
     *
     * @return last stored month, when it was fetched and whether the last attempt failed
     */
    public InflationStatus status() {
        return latest()
                .map(rate -> new InflationStatus(rate.month(), rate.fetchedAt(), lastFetchFailed))
                .orElse(new InflationStatus(null, null, lastFetchFailed));
    }

    private void fetch(YearMonth from, YearMonth to) {
        try {
            Instant now = clock.instant();
            for (MonthlyRate rate : source.fetch(from, to)) {
                store(rate, now);
            }
            lastFetchFailed = false;
        } catch (InflationSourceUnavailableException e) {
            lastFetchFailed = true;
            LOG.warn("IPCA not updated, the stored rates stay in use: {}", e.getMessage());
        }
    }

    private void store(MonthlyRate rate, Instant fetchedAt) {
        InflationRate stored = rates.findById(rate.month().toString())
                .map(existing -> {
                    existing.update(rate.percent(), fetchedAt);
                    return existing;
                })
                .orElseGet(() -> new InflationRate(rate.month(), rate.percent(), fetchedAt));
        rates.save(stored);
    }

    private Optional<InflationRate> latest() {
        return rates.findAll().stream().max(Comparator.comparing(InflationRate::month));
    }
}
