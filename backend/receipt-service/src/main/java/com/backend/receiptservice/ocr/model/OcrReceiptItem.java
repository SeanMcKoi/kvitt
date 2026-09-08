package com.backend.receiptservice.ocr.model;

import java.math.BigDecimal;

public record OcrReceiptItem(
        String name,
        BigDecimal quantity,
        BigDecimal price
) {}
