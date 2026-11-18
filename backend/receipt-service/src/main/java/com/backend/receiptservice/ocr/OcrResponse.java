package com.backend.receiptservice.ocr;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OcrResponse(
        String merchant,
        String location,
        LocalDate receiptDate,
        BigDecimal total,
        List<Item> items,
        String rawText,
        List<String> warnings
) {

    public record Item(
            String name,
            BigDecimal quantity,
            BigDecimal price
    ) {
    }
}
