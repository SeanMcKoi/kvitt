package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;

public record StoreSpendDto(String storeName, BigDecimal totalSpent, Long receiptCount) {
}
