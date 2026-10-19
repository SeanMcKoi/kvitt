package com.backend.analyticsservice.insights;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.ReceiptTotalDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.analysis.dto.TopItemDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record InsightInputs(
        BigDecimal periodTotal,
        long receiptCount,
        List<CategorySpendDto> categories,
        List<CategorySpendDto> baselineCategories,
        int baselinePeriods,
        List<StoreSpendDto> stores,
        Set<String> storesBefore,
        ReceiptTotalDto largestReceipt,
        List<TopItemDto> items
) {
}
