package com.backend.ocrservice.ocr.model;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OcrResponse(
        String merchant,
        String location,
        LocalDate receiptDate,
        BigDecimal total,
        List<OcrReceiptItem> items,
        String rawText,
        List<String> warnings
) {
}