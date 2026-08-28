package com.backend.kvitt.ocr;

import java.math.BigDecimal;

public record OcrReceiptItem(
        String name,
        BigDecimal quantity,
        BigDecimal price
) {
}