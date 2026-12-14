package com.planejamentomensal.summary.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.planejamentomensal.card.application.SaveCardUseCase;
import com.planejamentomensal.category.application.SaveCategoryUseCase;
import com.planejamentomensal.category.domain.CategoryDetails;
import com.planejamentomensal.entry.application.EntryCommands;
import com.planejamentomensal.entry.application.EntryLedger;
import com.planejamentomensal.entry.application.LedgerFixture;
import com.planejamentomensal.entry.application.ReviewItem;
import com.planejamentomensal.entry.domain.BillEntry;
import com.planejamentomensal.expense.application.VariableExpenseCommands;
import com.planejamentomensal.expense.domain.ExpenseDetails;
import com.planejamentomensal.member.application.SaveMemberUseCase;
import com.planejamentomensal.recurrence.application.RecurrenceCommands;
import com.planejamentomensal.recurrence.domain.IncomeType;
import com.planejamentomensal.recurrence.domain.Recurrence;
import com.planejamentomensal.recurrence.domain.RuleDetails;
import com.planejamentomensal.recurrence.domain.RuleKind;
import com.planejamentomensal.shared.application.Settings;
import com.planejamentomensal.shared.domain.BillingPeriod;
import com.planejamentomensal.shared.domain.Money;
import com.planejamentomensal.shared.domain.PaymentMethod;
import com.planejamentomensal.summary.domain.CategoryBudget;
import com.planejamentomensal.summary.domain.Indicators;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MonthlySummaryServiceTest {

    private static final BillingPeriod OCT = BillingPeriod.of(2026, 10);
    private static final BillingPeriod NOV = BillingPeriod.of(2026, 11);

    @Autowired private SaveMemberUseCase members;
    @Autowired private SaveCardUseCase cards;
    @Autowired private EntryLedger ledger;
    @Autowired private EntryCommands entryCommands;
    @Autowired private RecurrenceCommands recurrence;
    @Autowired private VariableExpenseCommands expenses;
    @Autowired private MonthlySummaryService service;
    @Autowired private CardBillSummaries cardSummaries;
    @Autowired private SaveCategoryUseCase categories;
    @Autowired private Settings settings;

    private LedgerFixture f;

    private BillEntry purchase(String description, String amount, BillingPeriod period, Integer n, Integer count) {
        return ledger.addPurchase(null, f.purchase(description, amount, LocalDate.of(2026, 10, 5), period, n, count, "PURCHASE"));
    }

    @BeforeEach
    void setUp() {
        f = new LedgerFixture(members, cards, "6");
        recurrence.create(RuleKind.INCOME, new RuleDetails("Salário", f.main, null, IncomeType.SALARY, Money.of("10000.00"),
                Recurrence.MONTHLY, 1, 5, OCT, null, null));
        recurrence.create(RuleKind.FIXED_EXPENSE, new RuleDetails("Aluguel", f.main, null, null, Money.of("2000.00"),
                Recurrence.MONTHLY, 1, 10, OCT, null, PaymentMethod.BOLETO));
        recurrence.create(RuleKind.FIXED_EXPENSE, new RuleDetails("NETFLIX.COM", f.main, null, null, Money.of("55.90"),
                Recurrence.MONTHLY, 1, 10, OCT, null, PaymentMethod.CARD));
        expenses.create(new ExpenseDetails(LocalDate.of(2026, 11, 3), null, "Feira", f.main, null, Money.of("300.00"),
                PaymentMethod.PIX));
        purchase("NETFLIX.COM", "55.90", NOV, null, null);
        BillEntry shared = purchase("MERCADO", "100.00", NOV, null, null);
        entryCommands.classify(shared.id(), null, false, List.of(new ReviewItem.Share(f.main, new BigDecimal("50"), null),
                new ReviewItem.Share(f.thirdParty, new BigDecimal("50"), null)), null, null);
        BillEntry hers = purchase("FARMACIA", "200.00", NOV, null, null);
        entryCommands.classify(hers.id(), null, false, List.of(new ReviewItem.Share(f.thirdParty, new BigDecimal("100"), null)),
                null, null);
        purchase("TV LOJA", "90.00", NOV, 1, 3);
    }

    @Test
    @DisplayName("RF-10, RF-11, XLS-04: household income adds third-party reimbursements; card-paid fixed expenses count once")
    void household() {
        MonthlySummary s = service.summary(NOV, null);
        assertThat(s.fixedTotal()).isEqualTo(Money.of("2000.00"));
        assertThat(s.variableTotal()).isEqualTo(Money.of("300.00"));
        assertThat(s.cardTotal()).isEqualTo(Money.of("445.90"));
        assertThat(s.mainIncome()).isEqualTo(Money.of("10000.00"));
        assertThat(s.reimbursements()).isEqualTo(Money.of("250.00"));
        assertThat(s.indicators().income()).isEqualTo(Money.of("10250.00"));
        assertThat(s.indicators().expense()).isEqualTo(Money.of("2745.90"));
        assertThat(s.indicators().balance()).isEqualTo(Money.of("7504.10"));
        assertThat(s.indicators().alert()).isEqualTo(Indicators.AlertLevel.NONE);
        assertThat(s.settlements()).singleElement().satisfies(t -> {
            assertThat(t.fromMemberId()).isEqualTo(f.thirdParty);
            assertThat(t.toMemberId()).isEqualTo(f.main);
            assertThat(t.amount()).isEqualTo(Money.of("250.00"));
        });
        assertThat(s.committedNext()).extracting(p -> p.amount().amount().toPlainString())
                .containsExactly("90.00", "90.00", "0.00");
        assertThat(s.pendingCount()).isEqualTo(4);
        assertThat(s.pendingAmount()).isEqualTo(Money.of("445.90"));
    }

    @Test
    @DisplayName("IMP-65: the overview totals card subscriptions and fixed expenses in subscription categories")
    void subscriptions() {
        long streaming = categories.create(new CategoryDetails("Streaming", null, "#6366F1", "repeat", true)).id();
        recurrence.create(RuleKind.FIXED_EXPENSE, new RuleDetails("Globoplay", f.main, streaming, null, Money.of("24.90"),
                Recurrence.MONTHLY, 1, 10, OCT, null, PaymentMethod.BOLETO));
        assertThat(service.summary(NOV, null).subscriptionTotal()).isEqualTo(Money.of("24.90"));
        BillEntry netflix = purchase("NETFLIX PREMIUM", "44.90", NOV, null, null);
        entryCommands.classify(netflix.id(), streaming, false, null, null, null);
        assertThat(service.summary(NOV, null).subscriptionTotal()).isEqualTo(Money.of("69.80"));
        assertThat(service.summary(NOV, f.thirdParty).subscriptionTotal()).isEqualTo(Money.ZERO);
    }

    @Test
    @DisplayName("RF-18, RN-33: a category over its budget shows how much it passed")
    void fixedBudget() {
        // Given a budget of 250 for groceries and 300 spent in November
        long groceries = categories.create(new CategoryDetails("Feira", null, "#16A34A", "cart", false,
                Money.of("250.00"))).id();
        expenses.create(new ExpenseDetails(LocalDate.of(2026, 11, 8), null, "Sacolão", f.main, groceries,
                Money.of("300.00"), PaymentMethod.PIX));
        // When
        MonthlySummary s = service.summary(NOV, null);
        // Then
        assertThat(s.budgets().get(groceries)).satisfies(b -> {
            assertThat(b.source()).isEqualTo(CategoryBudget.Source.FIXED);
            assertThat(b.status()).isEqualTo(CategoryBudget.Status.OVER);
            assertThat(b.overBy()).isEqualTo(Money.of("50.00"));
        });
        assertThat(service.summary(NOV, f.main).budgets()).isEmpty();
    }

    @Test
    @DisplayName("RN-31, RN-32: without a budget the category is estimated by its past average and its correction")
    void estimatedBudget() {
        // Given a home category with 400 in October only, the only past period with expenses
        long home = categories.create(new CategoryDetails("Casa", null, "#84CC16", "house", false)).id();
        recurrence.create(RuleKind.FIXED_EXPENSE, new RuleDetails("Condomínio", f.main, home, null, Money.of("400.00"),
                Recurrence.MONTHLY, 1, 10, OCT, null, PaymentMethod.BOLETO));
        // When no IPCA is stored, the estimate is the plain average
        assertThat(service.summary(NOV, null).budgets().get(home)).satisfies(b -> {
            assertThat(b.source()).isEqualTo(CategoryBudget.Source.ESTIMATED);
            assertThat(b.budget()).isEqualTo(Money.of("400.00"));
            assertThat(b.status()).isEqualTo(CategoryBudget.Status.WARNING);
        });
        // When the correction is an amount of 100
        settings.change(Map.of("budget-inflation-mode", "AMOUNT", "budget-inflation-value", "100"));
        assertThat(service.summary(NOV, null).budgets().get(home).budget()).isEqualTo(Money.of("500.00"));
        // When it is 10%
        settings.change(Map.of("budget-inflation-mode", "PERCENT", "budget-inflation-value", "10"));
        assertThat(service.summary(NOV, null).budgets().get(home).budget()).isEqualTo(Money.of("440.00"));
        // And "not classified" is never estimated
        assertThat(service.summary(NOV, null).budgets()).doesNotContainKey(null);
    }

    @Test
    @DisplayName("RF-15, RF-25: the member filter keeps only that member's incomes and shares")
    void memberFilter() {
        MonthlySummary mother = service.summary(NOV, f.thirdParty);
        assertThat(mother.cardTotal()).isEqualTo(Money.of("250.00"));
        assertThat(mother.indicators().income()).isEqualTo(Money.ZERO);
        assertThat(mother.reimbursements()).isEqualTo(Money.ZERO);
        assertThat(mother.members()).singleElement().satisfies(m -> assertThat(m.card()).isEqualTo(Money.of("250.00")));
        assertThat(mother.cards()).singleElement().satisfies(c -> assertThat(c.total()).isEqualTo(Money.of("300.00")));
        MonthlySummary house = service.summary(NOV, f.main);
        assertThat(house.indicators().income()).isEqualTo(Money.of("10000.00"));
        assertThat(house.cardTotal()).isEqualTo(Money.of("195.90"));
    }

    @Test
    @DisplayName("RF-36, RF-37, RF-14: card total with forecast dates, breakdown and future installments")
    void cardTotals() {
        CardBillSummary card = cardSummaries.forPeriod(NOV).stream().filter(c -> c.cardId() == f.card).findFirst().orElseThrow();
        assertThat(card.total()).isEqualTo(Money.of("445.90"));
        assertThat(card.breakdown().installments()).isEqualTo(Money.of("90.00"));
        assertThat(card.breakdown().single()).isEqualTo(Money.of("355.90"));
        assertThat(card.committedFuture()).isEqualTo(Money.of("180.00"));
        assertThat(card.bill().dueDate()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(card.bill().closingDate()).isEqualTo(LocalDate.of(2026, 11, 3));
        assertThat(card.bill().status()).isEqualTo("OPEN");
        CardBillSummary empty = cardSummaries.forPeriod(BillingPeriod.of(2027, 6)).stream()
                .filter(c -> c.cardId() == f.card).findFirst().orElseThrow();
        assertThat(empty.total()).isEqualTo(Money.ZERO);
        assertThat(empty.bill().cardBillId()).isNull();
    }

    @Test
    @DisplayName("RN-22, RF-36: without a closing date on the file, the closing is forecast before the file's due date")
    void closingFollowsFileDueDate() {
        ledger.recordBillFile(1L, f.card, OCT, null, LocalDate.of(2026, 11, 10), Money.of("445.90"), false, null);

        CardBillSummary card = cardSummaries.forPeriod(OCT).stream().filter(c -> c.cardId() == f.card).findFirst().orElseThrow();
        assertThat(card.bill().dueDate()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(card.bill().closingDate()).isEqualTo(LocalDate.of(2026, 11, 3));
    }

    @Test
    @DisplayName("IMP-65, RF-37: the card counts purchases of a category marked as subscription after they were classified")
    void cardSubscriptionsFollowCategory() {
        CategoryDetails unmarked = new CategoryDetails("Streaming", null, "#6366F1", "repeat", false);
        long streaming = categories.create(unmarked).id();
        BillEntry netflix = purchase("NETFLIX PREMIUM", "44.90", NOV, null, null);
        entryCommands.classify(netflix.id(), streaming, false, null, null, null);

        categories.update(streaming, new CategoryDetails("Streaming", null, "#6366F1", "repeat", true), null);

        CardBillSummary card = cardSummaries.forPeriod(NOV).stream().filter(c -> c.cardId() == f.card).findFirst().orElseThrow();
        assertThat(card.breakdown().subscriptions()).isEqualTo(Money.of("44.90"));
        assertThat(card.breakdown().single()).isEqualTo(Money.of("355.90"));
        assertThat(card.total()).isEqualTo(Money.of("490.80"));
    }
}
