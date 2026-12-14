package com.planejamentomensal.inflation.application;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * IPCA change of one month as read from the source (RN-32).
 *
 * @param month   calendar month
 * @param percent monthly change in percent, such as {@code 0.39}
 * @since 1.0
 */
public record MonthlyRate(YearMonth month, BigDecimal percent) {
}
