package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;

public record MonthlySpendDto(String month, BigDecimal totalSpent) {
}
