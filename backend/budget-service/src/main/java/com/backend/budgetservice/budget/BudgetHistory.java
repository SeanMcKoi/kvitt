package com.backend.budgetservice.budget;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.YearMonth;

@Entity
@Table(name = "budget_history")
public class BudgetHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false)
    private int month;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal budgetAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal spent;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fixedExpenses;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal totalUsed;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal remaining;

    protected BudgetHistory() {
    }

    public BudgetHistory(
            Long userId,
            YearMonth month,
            BigDecimal budgetAmount,
            BigDecimal spent,
            BigDecimal fixedExpenses,
            BigDecimal totalUsed,
            BigDecimal remaining
    ) {
        this.userId = userId;
        this.year = month.getYear();
        this.month = month.getMonthValue();
        this.budgetAmount = budgetAmount;
        this.spent = spent;
        this.fixedExpenses = fixedExpenses;
        this.totalUsed = totalUsed;
        this.remaining = remaining;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public int getYear() {
        return year;
    }

    public int getMonth() {
        return month;
    }

    public BigDecimal getBudgetAmount() {
        return budgetAmount;
    }

    public BigDecimal getSpent() {
        return spent;
    }

    public BigDecimal getFixedExpenses() {
        return fixedExpenses;
    }

    public BigDecimal getTotalUsed() {
        return totalUsed;
    }

    public BigDecimal getRemaining() {
        return remaining;
    }
}