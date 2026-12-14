package com.planejamentomensal.summary.application;

import com.planejamentomensal.category.application.CategoryQueries;
import com.planejamentomensal.category.application.CategoryView;
import com.planejamentomensal.inflation.application.InflationRates;
import com.planejamentomensal.shared.application.Setting;
import com.planejamentomensal.shared.application.Settings;
import com.planejamentomensal.shared.domain.BillingPeriod;
import com.planejamentomensal.shared.domain.Money;
import com.planejamentomensal.summary.domain.BudgetEstimator;
import com.planejamentomensal.summary.domain.CategoryBudget;
import com.planejamentomensal.summary.domain.CategoryTotalsCalculator.CategoryTotal;
import com.planejamentomensal.summary.domain.ExpenseLine;
import com.planejamentomensal.summary.domain.InflationAdjustment;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives each category of the overview its budget: the one set on the category, or the estimate from the past
 * periods (RF-18, RN-31 to RN-33).
 *
 * @since 1.0
 */
@Service
@Transactional(readOnly = true)
public class CategoryBudgets {

    private final PeriodData data;
    private final CategoryQueries categories;
    private final InflationRates inflation;
    private final Settings settings;

    /**
     * Creates the service.
     *
     * @param data       period data of the past periods
     * @param categories categories and their budgets
     * @param inflation  stored IPCA
     * @param settings   average window, inflation mode and warning percentage
     */
    public CategoryBudgets(PeriodData data, CategoryQueries categories, InflationRates inflation, Settings settings) {
        this.data = data;
        this.categories = categories;
        this.inflation = inflation;
        this.settings = settings;
    }

    /**
     * Compares the spending of each category of a period with its budget.
     *
     * @param period billing period
     * @param totals category totals of the period, household view
     * @return budget by category id; categories without budget nor estimate, and "not classified", are left out
     */
    public Map<Long, CategoryBudget> budgets(BillingPeriod period, List<CategoryTotal> totals) {
        Map<Long, CategoryView> byId = categories.all().stream()
                .filter(c -> !c.system())
                .collect(Collectors.toMap(CategoryView::id, Function.identity()));
        List<CategoryTotal> budgetable = totals.stream()
                .filter(t -> t.categoryId() != null && byId.containsKey(t.categoryId()))
                .toList();
        boolean estimating = budgetable.stream().anyMatch(t -> byId.get(t.categoryId()).budget() == null);
        Function<Long, Optional<Money>> estimates = estimating ? estimates(period) : id -> Optional.empty();
        int warningPercent = settings.getInt(Setting.BUDGET_WARNING_PERCENT);
        Map<Long, CategoryBudget> result = new LinkedHashMap<>();
        for (CategoryTotal total : budgetable) {
            Money fixed = byId.get(total.categoryId()).budget();
            Optional<CategoryBudget> budget = fixed != null
                    ? Optional.of(CategoryBudget.of(total.amount(), fixed, CategoryBudget.Source.FIXED, warningPercent))
                    : estimates.apply(total.categoryId()).map(estimate -> CategoryBudget.of(total.amount(), estimate,
                            CategoryBudget.Source.ESTIMATED, warningPercent));
            budget.ifPresent(b -> result.put(total.categoryId(), b));
        }
        return result;
    }

    private Function<Long, Optional<Money>> estimates(BillingPeriod period) {
        Map<BillingPeriod, Map<Long, Money>> history = history(period);
        InflationAdjustment adjustment = adjustment(history.keySet());
        return categoryId -> BudgetEstimator.estimate(history, categoryId, adjustment);
    }

    private Map<BillingPeriod, Map<Long, Money>> history(BillingPeriod period) {
        int months = settings.getInt(Setting.BUDGET_AVERAGE_MONTHS);
        Map<BillingPeriod, Map<Long, Money>> history = new LinkedHashMap<>();
        for (BillingPeriod past = period.plusMonths(-months); past.compareTo(period) < 0; past = past.next()) {
            Map<Long, Money> byCategory = new HashMap<>();
            for (ExpenseLine line : data.collect(past).expenses()) {
                if (line.categoryId() != null) {
                    byCategory.merge(line.categoryId(), line.amount(), Money::plus);
                }
            }
            history.put(past, byCategory);
        }
        return history;
    }

    private InflationAdjustment adjustment(Set<BillingPeriod> periods) {
        return switch (settings.get(Setting.BUDGET_INFLATION_MODE)) {
            case "PERCENT" -> new InflationAdjustment.Percent(settings.getDecimal(Setting.BUDGET_INFLATION_VALUE));
            case "AMOUNT" -> new InflationAdjustment.Amount(Money.of(settings.getDecimal(Setting.BUDGET_INFLATION_VALUE)));
            default -> ipca(periods);
        };
    }

    private InflationAdjustment ipca(Set<BillingPeriod> periods) {
        Map<YearMonth, BigDecimal> factors = inflation.factorsAfter(
                periods.stream().map(BillingPeriod::yearMonth).toList());
        return new InflationAdjustment.Ipca(periods.stream()
                .collect(Collectors.toMap(Function.identity(), p -> factors.get(p.yearMonth()))));
    }
}
