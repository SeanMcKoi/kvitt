package com.backend.budgetservice;

import com.backend.budgetservice.budget.Budget;
import com.backend.budgetservice.budget.BudgetHistory;
import com.backend.budgetservice.budget.BudgetHistoryRepository;
import com.backend.budgetservice.budget.BudgetRepository;
import com.backend.budgetservice.budget.BudgetService;
import com.backend.budgetservice.budget.FixedExpense;
import com.backend.budgetservice.budget.FixedExpenseRepository;
import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class BudgetServiceApplicationTests {

    @Test
    void createHistorySnapshotStoresCorrectValues() {

        Long userId = 1L;
        YearMonth month = YearMonth.of(2026, 9);

        BudgetRepository budgetRepository =
                mock(BudgetRepository.class);

        ReceiptRepository receiptRepository =
                mock(ReceiptRepository.class);

        FixedExpenseRepository fixedExpenseRepository =
                mock(FixedExpenseRepository.class);

        BudgetHistoryRepository budgetHistoryRepository =
                mock(BudgetHistoryRepository.class);

        BudgetService budgetService =
                new BudgetService(
                        budgetRepository,
                        receiptRepository,
                        fixedExpenseRepository,
                        budgetHistoryRepository
                );

        Budget budget =
                new Budget(
                        userId,
                        new BigDecimal("5000.00")
                );

        Receipt receipt =
                new Receipt(
                        1L,
                        userId,
                        LocalDate.of(2026, 9, 15),
                        new BigDecimal("2000.00")
                );

        FixedExpense fixedExpense =
                new FixedExpense(
                        userId,
                        new BigDecimal("1000.00"),
                        "Rent"
                );

        when(budgetRepository.findByUserId(userId))
                .thenReturn(Optional.of(budget));

        when(receiptRepository.findByUserId(userId))
                .thenReturn(List.of(receipt));

        when(fixedExpenseRepository.findByUserId(userId))
                .thenReturn(List.of(fixedExpense));

        when(budgetHistoryRepository.save(any(BudgetHistory.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        budgetService.createHistorySnapshot(
                userId,
                month
        );

        ArgumentCaptor<BudgetHistory> captor =
                ArgumentCaptor.forClass(BudgetHistory.class);

        verify(budgetHistoryRepository)
                .save(captor.capture());

        BudgetHistory history =
                captor.getValue();

        assertEquals(
                userId,
                history.getUserId()
        );

        assertEquals(
                2026,
                history.getYear()
        );

        assertEquals(
                9,
                history.getMonth()
        );

        assertEquals(
                new BigDecimal("5000.00"),
                history.getBudgetAmount()
        );

        assertEquals(
                new BigDecimal("2000.00"),
                history.getSpent()
        );

        assertEquals(
                new BigDecimal("1000.00"),
                history.getFixedExpenses()
        );

        assertEquals(
                new BigDecimal("3000.00"),
                history.getTotalUsed()
        );

        assertEquals(
                new BigDecimal("2000.00"),
                history.getRemaining()
        );
    }
}