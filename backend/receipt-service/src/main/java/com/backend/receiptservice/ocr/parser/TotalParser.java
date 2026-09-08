package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.OcrPatterns;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;

public class TotalParser {

    private static final Logger log =
            LoggerFactory.getLogger(TotalParser.class);

    public BigDecimal parse(String text) {

        BigDecimal total =
                findPatternAmount(
                        OcrPatterns.SUM_TOTAL,
                        text
                );

        if (total != null) {
            log.info(
                    "OCR TOTAL FOUND FROM SUM: {}",
                    total
            );

            return total;
        }

        total =
                findPatternAmount(
                        OcrPatterns.BANK_TOTAL,
                        text
                );

        if (total != null) {
            log.info(
                    "OCR TOTAL FOUND FROM BANK: {}",
                    total
            );

            return total;
        }

        String[] lines = text.split("\\R");

        total = findKeywordTotal(lines, "SUM");

        if (total != null) {
            log.info(
                    "OCR TOTAL FOUND FROM SUM LINE: {}",
                    total
            );

            return total;
        }

        total = findKeywordTotal(lines, "VARER");

        if (total != null) {
            log.info(
                    "OCR TOTAL FOUND FROM VARER LINE: {}",
                    total
            );

            return total;
        }

        total = findKeywordTotal(lines, "SUBTOTA", "SUBTOTAL");

        if (total != null) {
            log.info(
                    "OCR TOTAL FOUND FROM SUBTOTAL: {}",
                    total
            );

            return total;
        }

        log.warn("OCR TOTAL NOT FOUND");

        return null;
    }

    private BigDecimal findPatternAmount(
            java.util.regex.Pattern pattern,
            String text
    ) {

        Matcher matcher =
                pattern.matcher(text);

        if (!matcher.find()) {
            return null;
        }

        return parseAmount(
                matcher.group(1)
        );
    }

    private BigDecimal findKeywordTotal(
            String[] lines,
            String... keywords
    ) {

        for (String line : lines) {

            String upper =
                    line.toUpperCase(Locale.ROOT);

            boolean matches = false;

            for (String keyword : keywords) {
                if (upper.contains(keyword)) {
                    matches = true;
                    break;
                }
            }

            if (!matches) {
                continue;
            }

            BigDecimal amount =
                    findLastAmount(line);

            if (amount != null) {
                return amount;
            }
        }

        return null;
    }

    private BigDecimal findLastAmount(String line) {

        Matcher matcher =
                OcrPatterns.AMOUNT.matcher(line);

        BigDecimal amount = null;

        while (matcher.find()) {
            amount = parseAmount(
                    matcher.group(1)
            );
        }

        return amount;
    }

    private BigDecimal parseAmount(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            String normalized =
                    value
                            .trim()
                            .replace(" ", "");

            if (normalized.contains(",")
                    && normalized.contains(".")) {

                if (normalized.lastIndexOf(',')
                        > normalized.lastIndexOf('.')) {

                    normalized =
                            normalized
                                    .replace(".", "")
                                    .replace(",", ".");

                } else {

                    normalized =
                            normalized.replace(",", "");
                }

            } else if (normalized.contains(",")) {

                normalized =
                        normalized.replace(",", ".");

            } else if (normalized.contains(".")) {

                int decimalPosition =
                        normalized.lastIndexOf('.');

                int digitsAfterDecimal =
                        normalized.length()
                                - decimalPosition
                                - 1;

                if (digitsAfterDecimal != 2) {

                    normalized =
                            normalized.replace(
                                    ".",
                                    ""
                            );
                }
            }

            return new BigDecimal(normalized);

        } catch (NumberFormatException e) {

            log.warn(
                    "Could not parse amount: '{}'",
                    value
            );

            return null;
        }
    }
}