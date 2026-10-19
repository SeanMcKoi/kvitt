package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StoreSpendDto(String storeName, BigDecimal totalSpent, Long receiptCount, LocalDate lastVisit) {
}
