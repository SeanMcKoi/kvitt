package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySpendDto(LocalDate date, BigDecimal totalSpent, Long receiptCount) {
}
