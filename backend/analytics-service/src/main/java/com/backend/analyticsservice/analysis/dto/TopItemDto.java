package com.backend.analyticsservice.analysis.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TopItemDto(
        String name,
        BigDecimal totalSpent,
        Long purchaseCount,
        BigDecimal totalQuantity,
        BigDecimal averageUnitPrice,
        BigDecimal lastUnitPrice,
        LocalDate lastPurchased
) {
}
