package com.backend.budgetservice.budget;

import java.math.BigDecimal;

public class BudgetResponse {

    private Long id;
    private Long userId;
    private BigDecimal amount;

    public BudgetResponse() {
    }

    public BudgetResponse(Long id, Long userId, BigDecimal amount) {
        this.id = id;
        this.userId = userId;
        this.amount = amount;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}