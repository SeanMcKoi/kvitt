
package com.backend.budgetservice.budget;

import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ReceiptRepository receiptRepository;
    private final FixedExpenseRepository fixedExpenseRepository;
    private final BudgetHistoryRepository budgetHistoryRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            ReceiptRepository receiptRepository,
            FixedExpenseRepository fixedExpenseRepository,
            BudgetHistoryRepository budgetHistoryRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.receiptRepository = receiptRepository;
        this.fixedExpenseRepository = fixedExpenseRepository;
        this.budgetHistoryRepository = budgetHistoryRepository;
    }

    public Optional<Budget> getBudget(Long userId) {
        return budgetRepository.findByUserId(userId);
    }

    public Budget createOrUpdateBudget(
            Long userId,
            BigDecimal amount
    ) {
        Budget budget = budgetRepository.findByUserId(userId)
                .orElse(new Budget());

        budget.setUserId(userId);
        budget.setAmount(amount);

        return budgetRepository.save(budget);
    }

    public BigDecimal getSpentThisMonth(Long userId) {

        List<Receipt> receipts =
                receiptRepository.findByUserId(userId);

        LocalDate now = LocalDate.now();

        LocalDate startOfMonth =
                now.withDayOfMonth(1);

        LocalDate startOfNextMonth =
                startOfMonth.plusMonths(1);

        return receipts.stream()
                .filter(receipt ->
                        receipt.getReceiptDate() != null
                )
                .filter(receipt ->
                        !receipt.getReceiptDate()
                                .isBefore(startOfMonth)
                )
                .filter(receipt ->
                        receipt.getReceiptDate()
                                .isBefore(startOfNextMonth)
                )
                .map(Receipt::getTotalAmount)
                .filter(amount ->
                        amount != null
                )
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }

    // Sub-budget spending

    public Map<Long, BigDecimal> getSubBudgetSpendingThisMonth(
            Long userId
    ) {
        YearMonth currentMonth = YearMonth.now();
        LocalDate startDate = currentMonth.atDay(1);
        LocalDate endDate = currentMonth.plusMonths(1).atDay(1);

        Map<Long, BigDecimal> spending = new HashMap<>();

        receiptRepository.findByUserId(userId).forEach(receipt -> {
            if (receipt.getSubBudgetId() == null
                    || receipt.getReceiptDate() == null
                    || receipt.getTotalAmount() == null) {
                return;
            }

            if (!receipt.getReceiptDate().isBefore(startDate)
                    && receipt.getReceiptDate().isBefore(endDate)) {
                spending.merge(
                        receipt.getSubBudgetId(),
                        receipt.getTotalAmount(),
                        BigDecimal::add
                );
            }
        });

        return spending;
    }

    public Optional<BudgetSummary> getBudgetSummary(Long userId) {
        return budgetRepository.findByUserId(userId)
                .map(budget -> buildSummary(userId, budget));
    }

    private BudgetSummary buildSummary(Long userId, Budget budget) {

        BigDecimal spent =
                getSpentThisMonth(userId);

        BigDecimal fixedExpenses =
                fixedExpenseRepository.findByUserId(userId)
                        .stream()
                        .map(FixedExpense::getAmount)
                        .filter(amount ->
                                amount != null
                        )
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal budgetAmount =
                budget.getAmount();

        BigDecimal totalUsed =
                spent.add(fixedExpenses);

        BigDecimal remaining =
                budgetAmount.subtract(totalUsed);

        double percentageUsed;

        if (budgetAmount.compareTo(BigDecimal.ZERO) == 0) {
            percentageUsed = 0;
        } else {
            percentageUsed =
                    totalUsed
                            .divide(
                                    budgetAmount,
                                    4,
                                    RoundingMode.HALF_UP
                            )
                            .multiply(
                                    BigDecimal.valueOf(100)
                            )
                            .doubleValue();
        }

        return new BudgetSummary(
                budgetAmount,
                spent,
                fixedExpenses,
                remaining,
                percentageUsed
        );
    }

    public List<FixedExpense> getFixedExpenses(Long userId) {
        return fixedExpenseRepository.findByUserId(userId);
    }

    public FixedExpense addFixedExpense(
            Long userId,
            BigDecimal amount,
            String category
    ) {
        FixedExpense fixedExpense =
                new FixedExpense(
                        userId,
                        amount,
                        category
                );

        return fixedExpenseRepository.save(fixedExpense);
    }

    public void deleteFixedExpense(
            Long userId,
            Long expenseId
    ) {
        fixedExpenseRepository.findById(expenseId)
                .filter(expense ->
                        expense.getUserId().equals(userId)
                )
                .ifPresent(fixedExpenseRepository::delete);
    }

    public List<BudgetHistory> getBudgetHistory(Long userId) {
        return budgetHistoryRepository
                .findByUserIdOrderByYearDescMonthDesc(userId);
    }

    public Optional<BudgetHistory> getBudgetHistoryForMonth(
            Long userId,
            int year,
            int month
    ) {
        return budgetHistoryRepository
                .findByUserIdAndYearAndMonth(
                        userId,
                        year,
                        month
                );
    }

    public BudgetHistory createHistorySnapshot(
            Long userId,
            YearMonth month
    ) {

        Budget budget = budgetRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new RuntimeException("Budget not found")
                );

        BigDecimal spent =
                getSpentForMonth(userId, month);

        BigDecimal fixedExpenses =
                fixedExpenseRepository.findByUserId(userId)
                        .stream()
                        .map(FixedExpense::getAmount)
                        .filter(amount ->
                                amount != null
                        )
                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add
                        );

        BigDecimal budgetAmount =
                budget.getAmount();

        BigDecimal totalUsed =
                spent.add(fixedExpenses);

        BigDecimal remaining =
                budgetAmount.subtract(totalUsed);

        BudgetHistory history = new BudgetHistory(
                userId,
                month,
                budgetAmount,
                spent,
                fixedExpenses,
                totalUsed,
                remaining
        );

        return budgetHistoryRepository.save(history);
    }

    private BigDecimal getSpentForMonth(
            Long userId,
            YearMonth month
    ) {

        List<Receipt> receipts =
                receiptRepository.findByUserId(userId);

        LocalDate startOfMonth =
                month.atDay(1);

        LocalDate startOfNextMonth =
                month.plusMonths(1).atDay(1);

        return receipts.stream()
                .filter(receipt ->
                        receipt.getReceiptDate() != null
                )
                .filter(receipt ->
                        !receipt.getReceiptDate()
                                .isBefore(startOfMonth)
                )
                .filter(receipt ->
                        receipt.getReceiptDate()
                                .isBefore(startOfNextMonth)
                )
                .map(Receipt::getTotalAmount)
                .filter(amount ->
                        amount != null
                )
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }
}
