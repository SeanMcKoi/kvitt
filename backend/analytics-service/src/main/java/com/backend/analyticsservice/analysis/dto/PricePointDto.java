package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PricePointDto(LocalDate date, String storeName, BigDecimal unitPrice) {
}
