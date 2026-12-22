package com.planejamentomensal.summary.domain;

import com.planejamentomensal.shared.domain.Money;
import java.math.BigDecimal;

/**
 * Budget of a category in a period compared with what it spent (RF-18, RN-33).
 *
 * @param budget      budget of the period
 * @param source      set by the user or estimated
 * @param status      within, near or over the budget
 * @param percentUsed spent ÷ budget × 100, one decimal
 * @param overBy      spent − budget when over, otherwise zero
 * @since 1.0
 */
public record CategoryBudget(Money budget, Source source, Status status, BigDecimal percentUsed, Money overBy) {

    /** Where the budget comes from. */
    public enum Source {
        /** Set on the category (RF-18). */
        FIXED,
        /** Average of the past periods corrected by inflation (RN-31, RN-32). */
        ESTIMATED
    }

    /** How the spending compares with the budget (RN-33). */
    public enum Status {
        /** Below the warning percentage. */
        OK,
        /** At or above the warning percentage, not over. */
        WARNING,
        /** Spent more than the budget. */
        OVER
    }

    /**
     * Compares what a category spent with its budget (RN-33).
     *
     * @param spent          spending of the period
     * @param budget         positive budget
     * @param source         where the budget comes from
     * @param warningPercent share of the budget that turns it yellow
     * @return the comparison
     */
    public static CategoryBudget of(Money spent, Money budget, Source source, int warningPercent) {
        BigDecimal used = Percentages.of(spent, budget);
        boolean over = spent.compareTo(budget) > 0;
        Status status = over ? Status.OVER
                : used.compareTo(BigDecimal.valueOf(warningPercent)) >= 0 ? Status.WARNING : Status.OK;
        return new CategoryBudget(budget, source, status, used, over ? spent.minus(budget) : Money.ZERO);
    }
}
