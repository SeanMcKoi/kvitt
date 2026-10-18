package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ReceiptParsingException;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.ocr.strategy.DefaultReceiptStrategy;
import com.backend.receiptservice.ocr.strategy.ReceiptParsingStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReceiptParser {

    private static final Logger log = LoggerFactory.getLogger(ReceiptParser.class);

    private final MerchantParser merchantParser;
    private final List<ReceiptParsingStrategy> strategies;
    private final DefaultReceiptStrategy defaultStrategy;

    public ReceiptParser(List<ReceiptParsingStrategy> strategies, DefaultReceiptStrategy defaultStrategy) {
        this.merchantParser = new MerchantParser();
        this.strategies = strategies;
        this.defaultStrategy = defaultStrategy;
    }

    public OcrResponse parse(String rawText) {
        log.info("========== START RECEIPT PARSING ==========");

        if (rawText == null || rawText.isBlank()) {
            throw new ReceiptParsingException("OCR returnerte ingen tekst.");
        }

        String merchant = merchantParser.parse(rawText);

        // Find store-specific strategy, fallback to default strategy if unmatched
        ReceiptParsingStrategy strategy = strategies.stream()
                .filter(s -> !(s instanceof DefaultReceiptStrategy))
                .filter(s -> s.supports(merchant))
                .findFirst()
                .orElse(defaultStrategy);

        log.info("Selected Parsing Strategy: {}", strategy.getClass().getSimpleName());

        return strategy.parse(rawText, merchant);
    }
}