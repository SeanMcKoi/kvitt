package com.backend.kvitt.ocr;

import com.backend.kvitt.receipt.ReceiptItem;

import java.util.List;

public record OcrResponse(
        String merchant,
        String date,
        Double total,
        List<ReceiptItem> items,
        String rawText
) {
}