package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;

public record CategorySpendDto(String category, BigDecimal totalSpent, Long itemCount) {
}
