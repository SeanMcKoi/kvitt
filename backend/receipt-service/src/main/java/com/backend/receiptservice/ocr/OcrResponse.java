package com.backend.receiptservice.ocr;

import com.backend.receiptservice.receipt.ReceiptItem;
import java.util.List;

public record OcrResponse(
        String merchant,
        String location,
        String date,
        Double total,
        List<ReceiptItem> items,
        String rawText
) {}
