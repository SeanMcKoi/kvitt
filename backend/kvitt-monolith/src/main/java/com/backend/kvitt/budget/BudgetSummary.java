package com.backend.kvitt.budget;

import java.math.BigDecimal;

public record BudgetSummary(
        BigDecimal budget,
        BigDecimal spent,
        BigDecimal remaining,
        double percentageUsed
) {
}