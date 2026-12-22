package com.planejamentomensal.inflation.api;

import com.planejamentomensal.inflation.application.InflationStatus;
import java.time.Instant;

/**
 * What the app knows about the IPCA (RN-32).
 *
 * @param latestMonth     last month with a stored rate as {@code yyyy-MM}, or {@code null} when none was fetched
 * @param fetchedAt       when the newest rate was fetched, or {@code null}
 * @param lastFetchFailed {@code true} when the last attempt could not reach IBGE
 * @since 1.0
 */
public record InflationModel(String latestMonth, Instant fetchedAt, boolean lastFetchFailed) {

    /**
     * Copies a status.
     *
     * @param status status
     * @return its model
     */
    public static InflationModel of(InflationStatus status) {
        return new InflationModel(status.latestMonth() == null ? null : status.latestMonth().toString(),
                status.fetchedAt(), status.lastFetchFailed());
    }
}
