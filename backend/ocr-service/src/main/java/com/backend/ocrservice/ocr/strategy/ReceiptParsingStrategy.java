package com.backend.ocrservice.ocr.strategy;

import com.backend.ocrservice.ocr.model.OcrResponse;

public interface ReceiptParsingStrategy {
    boolean supports(String merchant);
    OcrResponse parse(String rawText, String merchant);
}