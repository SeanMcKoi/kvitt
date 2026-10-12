package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

public class MerchantParser {

    private static final Logger log = LoggerFactory.getLogger(MerchantParser.class);

    public String parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        String upper = text.toUpperCase(Locale.ROOT);

        // 1. Direct Enum Match
        for (Merchants merchant : Merchants.values()) {
            if (upper.contains(merchant.getValue().toUpperCase(Locale.ROOT))) {
                log.info("OCR MERCHANT FOUND: {}", merchant.getValue());
                return merchant.getValue();
            }
        }

        // 2. OCR Fuzzy Glitch Recovery (e.g. SEMA 1000, REYA 1000, K1WI)
        if (upper.contains("SEMA 1000") || upper.contains("REYA 1000") || upper.contains("REMA1 000") || upper.contains("REMA1000")) {
            log.info("OCR MERCHANT FOUND (FUZZY): REMA 1000");
            return Merchants.REMA_1000.getValue();
        }

        if (upper.contains("K1WI") || upper.contains("KIWL") || upper.contains("MARKVEIEN")) {
            log.info("OCR MERCHANT FOUND (FUZZY): KIWI");
            return Merchants.KIWI.getValue();
        }

        if (upper.contains("COOP")) {
            log.info("OCR MERCHANT FOUND (FUZZY): COOP EXTRA");
            return Merchants.COOP_EXTRA.getValue();
        }

        log.warn("OCR MERCHANT NOT FOUND");
        return null;
    }
}