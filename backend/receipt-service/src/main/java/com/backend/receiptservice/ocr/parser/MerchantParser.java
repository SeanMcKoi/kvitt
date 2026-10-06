package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Locale;

public class MerchantParser {

    private static final Logger log =
            LoggerFactory.getLogger(MerchantParser.class);

    public String parse(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        String normalizedText = text.trim().toUpperCase(Locale.ROOT);

        return Arrays.stream(Merchants.values())
                .map(Merchants::getValue)
                .filter(normalizedText::contains)
                .findFirst()
                .orElse(null);
        }
}