package com.backend.ocrservice.ocr.model;

import java.math.BigDecimal;
import java.util.List;

public record AiReceiptResult(
        String merchant,
        String location,
        String receiptDate, // YYYY-MM-DD
        BigDecimal total,
        List<AiItem> items
) {
    public record AiItem(
            String name,
            BigDecimal quantity,
            BigDecimal price
    ) {}
}