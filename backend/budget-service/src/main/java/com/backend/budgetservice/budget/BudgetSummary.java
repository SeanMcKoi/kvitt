package com.backend.budgetservice.budget;

import java.math.BigDecimal;

public class BudgetSummary {

    private BigDecimal budget;
    private BigDecimal spent;
    private BigDecimal fixedExpenses;
    private BigDecimal remaining;
    private double percentageUsed;

    public BudgetSummary() {
    }

    public BudgetSummary(
            BigDecimal budget,
            BigDecimal spent,
            BigDecimal fixedExpenses,
            BigDecimal remaining,
            double percentageUsed
    ) {
        this.budget = budget;
        this.spent = spent;
        this.fixedExpenses = fixedExpenses;
        this.remaining = remaining;
        this.percentageUsed = percentageUsed;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public BigDecimal getSpent() {
        return spent;
    }

    public BigDecimal getFixedExpenses() {
        return fixedExpenses;
    }

    public BigDecimal getRemaining() {
        return remaining;
    }

    public double getPercentageUsed() {
        return percentageUsed;
    }
}