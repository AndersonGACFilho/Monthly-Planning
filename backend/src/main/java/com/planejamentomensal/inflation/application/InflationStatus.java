package com.planejamentomensal.inflation.application;

import java.time.Instant;
import java.time.YearMonth;

/**
 * What the app knows about the IPCA (RN-32).
 *
 * @param latestMonth  last month with a stored rate, or {@code null} when none was ever fetched
 * @param fetchedAt    when the newest rate was fetched, or {@code null}
 * @param lastFetchFailed {@code true} when the last attempt in this session could not reach the source
 * @since 1.0
 */
public record InflationStatus(YearMonth latestMonth, Instant fetchedAt, boolean lastFetchFailed) {
}
