package com.backend.budgetservice.budget;

import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BudgetServiceTest {

    private static final long USER = 1L;

    private final BudgetRepository budgets = mock(BudgetRepository.class);
    private final ReceiptRepository receipts = mock(ReceiptRepository.class);
    private final FixedExpenseRepository fixedExpenses = mock(FixedExpenseRepository.class);
    private final BudgetHistoryRepository history = mock(BudgetHistoryRepository.class);

    private final BudgetService service = new BudgetService(budgets, receipts, fixedExpenses, history);

    private final YearMonth thisMonth = YearMonth.now();

    @Test
    void summaryOnlyCountsReceiptsFromThisMonth() {
        when(budgets.findByUserId(USER)).thenReturn(Optional.of(new Budget(USER, new BigDecimal("8000"))));
        when(receipts.findByUserId(USER)).thenReturn(List.of(
                receipt(1, thisMonth.atDay(1), "1200.50"),
                receipt(2, thisMonth.atEndOfMonth(), "300.00"),
                receipt(3, thisMonth.minusMonths(1).atEndOfMonth(), "999.00"),
                receipt(4, thisMonth.plusMonths(1).atDay(1), "999.00"),
                receipt(5, null, "999.00"),
                receipt(6, thisMonth.atDay(2), null)
        ));
        when(fixedExpenses.findByUserId(USER)).thenReturn(List.of(
                new FixedExpense(USER, new BigDecimal("4500"), "Rent"),
                new FixedExpense(USER, null, "Unknown")
        ));

        BudgetSummary summary = service.getBudgetSummary(USER).orElseThrow();

        assertThat(summary.getSpent()).isEqualByComparingTo("1500.50");
        assertThat(summary.getFixedExpenses()).isEqualByComparingTo("4500");
        assertThat(summary.getRemaining()).isEqualByComparingTo("1999.50");
        assertThat(summary.getPercentageUsed()).isEqualTo(75.01);
    }

    @Test
    void zeroBudgetReportsZeroPercentInsteadOfDividingByZero() {
        when(budgets.findByUserId(USER)).thenReturn(Optional.of(new Budget(USER, BigDecimal.ZERO)));
        when(receipts.findByUserId(USER)).thenReturn(List.of(receipt(1, thisMonth.atDay(1), "100")));
        when(fixedExpenses.findByUserId(USER)).thenReturn(List.of());

        BudgetSummary summary = service.getBudgetSummary(USER).orElseThrow();

        assertThat(summary.getPercentageUsed()).isZero();
        assertThat(summary.getRemaining()).isEqualByComparingTo("-100");
    }

    @Test
    void noBudgetMeansNoSummary() {
        when(budgets.findByUserId(USER)).thenReturn(Optional.empty());

        assertThat(service.getBudgetSummary(USER)).isEmpty();
    }

    @Test
    void subBudgetSpendingIsGroupedForThisMonth() {
        when(receipts.findByUserId(USER)).thenReturn(List.of(
                receipt(1, thisMonth.atDay(3), "100", 10L),
                receipt(2, thisMonth.atDay(4), "50", 10L),
                receipt(3, thisMonth.atDay(5), "70", 20L),
                receipt(4, thisMonth.minusMonths(1).atDay(5), "999", 10L),
                receipt(5, thisMonth.atDay(6), "999", null)
        ));

        Map<Long, BigDecimal> spending = service.getSubBudgetSpendingThisMonth(USER);

        assertThat(spending).containsOnlyKeys(10L, 20L);
        assertThat(spending.get(10L)).isEqualByComparingTo("150");
        assertThat(spending.get(20L)).isEqualByComparingTo("70");
    }

    @Test
    void savingABudgetUpdatesTheExistingOne() {
        Budget existing = new Budget(USER, new BigDecimal("5000"));
        when(budgets.findByUserId(USER)).thenReturn(Optional.of(existing));
        when(budgets.save(any(Budget.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Budget saved = service.createOrUpdateBudget(USER, new BigDecimal("6000"));

        assertThat(saved).isSameAs(existing);
        assertThat(saved.getAmount()).isEqualByComparingTo("6000");
    }

    @Test
    void fixedExpenseOfAnotherUserIsNotDeleted() {
        FixedExpense othersExpense = new FixedExpense(2L, new BigDecimal("100"), "Gym");
        when(fixedExpenses.findById(5L)).thenReturn(Optional.of(othersExpense));

        service.deleteFixedExpense(USER, 5L);

        verify(fixedExpenses, never()).delete(any());
    }

    private static Receipt receipt(long id, LocalDate date, String total) {
        return receipt(id, date, total, null);
    }

    private static Receipt receipt(long id, LocalDate date, String total, Long subBudgetId) {
        Receipt receipt = new Receipt(id, USER, date, total == null ? null : new BigDecimal(total));
        receipt.setSubBudgetId(subBudgetId);
        return receipt;
    }
}
