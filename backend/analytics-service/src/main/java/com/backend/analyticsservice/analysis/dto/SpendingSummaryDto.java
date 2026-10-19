package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;

public record SpendingSummaryDto(Long receiptCount, BigDecimal totalSpent, Long itemCount) {
}
