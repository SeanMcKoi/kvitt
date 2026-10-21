package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReceiptTotalDto(String storeName, LocalDate date, BigDecimal totalAmount) {
}
