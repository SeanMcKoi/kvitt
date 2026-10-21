package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;

public record MonthlyCategorySpendDto(String month, String category, BigDecimal totalSpent) {
}
