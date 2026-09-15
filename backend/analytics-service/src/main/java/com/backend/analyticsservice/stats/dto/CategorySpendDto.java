package com.backend.analyticsservice.stats.dto;

import java.math.BigDecimal;

public record CategorySpendDto(String category, BigDecimal totalSpent, Long itemCount) {
}
