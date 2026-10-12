package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.model.OcrResponse;

public interface ReceiptParsingStrategy {
    boolean supports(String merchant);
    OcrResponse parse(String rawText, String merchant);
}