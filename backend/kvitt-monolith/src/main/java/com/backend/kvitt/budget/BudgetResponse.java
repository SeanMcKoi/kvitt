package com.backend.kvitt.budget;

import java.math.BigDecimal;

public record BudgetResponse(
        Long id,
        Long userId,
        BigDecimal amount
) {
}