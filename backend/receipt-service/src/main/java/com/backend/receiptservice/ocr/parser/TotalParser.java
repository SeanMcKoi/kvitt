package com.backend.receiptservice.ocr.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TotalParser {

    private static final Logger log = LoggerFactory.getLogger(TotalParser.class);

    private static final Pattern TOTAL_PATTERN = Pattern.compile(
            "(?i)(?:BANK|SUM|TOTAL|AM JUNT|TOTAL AMOUNT)\\s*[:\\s]*(?:NOK|KR)?[:\\s]*(\\d{1,4}[.,\\s]\\s*\\d{2})"
    );

    public BigDecimal parse(String text) {
        if (text == null || text.isBlank()) return null;

        Matcher matcher = TOTAL_PATTERN.matcher(text);
        if (matcher.find()) {
            BigDecimal total = parseAmount(matcher.group(1));
            if (total != null) {
                log.info("OCR TOTAL FOUND: {}", total);
                return total;
            }
        }

        // Fallback: Check lines from bottom up
        String[] lines = text.split("\\R");
        for (int i = lines.length - 1; i >= 0; i--) {
            String upper = lines[i].toUpperCase(Locale.ROOT);
            if (upper.contains("BANK") || upper.contains("SUM") || upper.contains("TOTAL")) {
                Matcher m = Pattern.compile("(\\d{1,4}[.,\\s]\\s*\\d{2})").matcher(lines[i]);
                if (m.find()) {
                    BigDecimal total = parseAmount(m.group(1));
                    if (total != null) {
                        log.info("OCR TOTAL FOUND (FALLBACK): {}", total);
                        return total;
                    }
                }
            }
        }

        log.warn("OCR TOTAL NOT FOUND");
        return null;
    }

    private BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value.replaceAll("\\s+", "").replace(",", "."));
        } catch (Exception e) {
            return null;
        }
    }
}