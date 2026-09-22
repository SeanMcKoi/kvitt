package com.backend.budgetservice.budget;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class BudgetHistoryScheduler {

    private final BudgetService budgetService;
    private final BudgetRepository budgetRepository;

    public BudgetHistoryScheduler(
            BudgetService budgetService,
            BudgetRepository budgetRepository
    ) {
        this.budgetService = budgetService;
        this.budgetRepository = budgetRepository;
    }

    @Scheduled(cron = "0 0 0 1 * *")
    public void createMonthlySnapshots() {

        YearMonth previousMonth =
                YearMonth.now().minusMonths(1);

        budgetRepository.findAll()
                .forEach(budget -> {

                    Long userId = budget.getUserId();

                    if (budgetService.getBudgetHistoryForMonth(
                            userId,
                            previousMonth.getYear(),
                            previousMonth.getMonthValue()
                    ).isEmpty()) {

                        budgetService.createHistorySnapshot(
                                userId,
                                previousMonth
                        );
                    }
                });
    }
}

