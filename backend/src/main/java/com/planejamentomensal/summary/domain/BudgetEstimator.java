package com.planejamentomensal.summary.domain;

import com.planejamentomensal.shared.domain.BillingPeriod;
import com.planejamentomensal.shared.domain.Money;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Estimates the budget of a category that has none from its past spending (RN-31, RN-32).
 *
 * @since 1.0
 */
public final class BudgetEstimator {

    private BudgetEstimator() {
    }

    /**
     * Averages what a category spent in the past periods that had any household expense, corrected by inflation.
     *
     * @param history    spending by category of each past period; a period without expenses has an empty map
     * @param categoryId category
     * @param adjustment inflation correction
     * @return the estimate, or empty when no past period had expenses or the estimate is not positive
     */
    public static Optional<Money> estimate(Map<BillingPeriod, Map<Long, Money>> history, long categoryId,
            InflationAdjustment adjustment) {
        Map<BillingPeriod, Money> spent = new LinkedHashMap<>();
        history.forEach((period, byCategory) -> {
            if (!byCategory.isEmpty()) {
                spent.put(period, byCategory.getOrDefault(categoryId, Money.ZERO));
            }
        });
        if (spent.isEmpty()) {
            return Optional.empty();
        }
        Money estimate = adjustment.average(spent);
        return estimate.isNegative() || estimate.isZero() ? Optional.empty() : Optional.of(estimate);
    }
}
