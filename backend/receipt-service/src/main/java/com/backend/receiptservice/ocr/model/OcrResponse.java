package com.backend.receiptservice.ocr.model;

import com.backend.receiptservice.receipt.ReceiptItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OcrResponse(
        String merchant,
        String location,
        LocalDate receiptDate,
        BigDecimal total,
        List<ReceiptItem> items,
        String rawText,
        List<String> warnings
) {
}