package com.backend.analyticsservice.stats.dto;

import java.math.BigDecimal;

public record SpendingSummaryDto(Long receiptCount, BigDecimal totalSpent) {
}
