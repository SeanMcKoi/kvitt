package com.backend.receiptservice.ocr;

import java.math.BigDecimal;

public record OcrReceiptItem(
        String name,
        BigDecimal quantity,
        BigDecimal price
) {}
