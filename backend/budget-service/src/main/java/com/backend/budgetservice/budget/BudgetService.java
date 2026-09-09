package com.backend.budgetservice.budget;

import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ReceiptRepository receiptRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            ReceiptRepository receiptRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.receiptRepository = receiptRepository;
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

    public BudgetSummary getBudgetSummary(Long userId) {

        Budget budget = budgetRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new RuntimeException("Budget not found")
                );

        BigDecimal spent =
                getSpentThisMonth(userId);

        BigDecimal budgetAmount =
                budget.getAmount();

        BigDecimal remaining =
                budgetAmount.subtract(spent);

        double percentageUsed;

        if (budgetAmount.compareTo(BigDecimal.ZERO) == 0) {
            percentageUsed = 0;
        } else {
            percentageUsed =
                    spent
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
                remaining,
                percentageUsed
        );
    }
}