package com.backend.analyticsservice.stats.dto;

import java.math.BigDecimal;

public record MonthlySpendDto(String month, BigDecimal totalSpent) {
}
