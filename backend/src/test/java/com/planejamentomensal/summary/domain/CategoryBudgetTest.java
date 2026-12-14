package com.planejamentomensal.summary.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.planejamentomensal.shared.domain.Money;
import com.planejamentomensal.summary.domain.CategoryBudget.Source;
import com.planejamentomensal.summary.domain.CategoryBudget.Status;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CategoryBudgetTest {

    private static final Money BUDGET = Money.of("1000.00");

    @Test
    @DisplayName("RN-33: below the warning share the budget is OK")
    void ok() {
        CategoryBudget budget = CategoryBudget.of(Money.of("500.00"), BUDGET, Source.FIXED, 80);
        assertThat(budget.status()).isEqualTo(Status.OK);
        assertThat(budget.percentUsed()).isEqualByComparingTo("50.0");
        assertThat(budget.overBy()).isEqualTo(Money.ZERO);
        assertThat(budget.source()).isEqualTo(Source.FIXED);
    }

    @Test
    @DisplayName("RN-33: from the warning share up to the budget itself it is a warning")
    void warning() {
        assertThat(CategoryBudget.of(Money.of("800.00"), BUDGET, Source.FIXED, 80).status()).isEqualTo(Status.WARNING);
        assertThat(CategoryBudget.of(Money.of("1000.00"), BUDGET, Source.FIXED, 80).status()).isEqualTo(Status.WARNING);
    }

    @Test
    @DisplayName("RF-18, RN-33: spending more than the budget is over by the difference")
    void over() {
        CategoryBudget budget = CategoryBudget.of(Money.of("1250.50"), BUDGET, Source.ESTIMATED, 80);
        assertThat(budget.status()).isEqualTo(Status.OVER);
        assertThat(budget.overBy()).isEqualTo(Money.of("250.50"));
        assertThat(budget.percentUsed()).isEqualByComparingTo("125.1");
        assertThat(budget.source()).isEqualTo(Source.ESTIMATED);
    }
}
