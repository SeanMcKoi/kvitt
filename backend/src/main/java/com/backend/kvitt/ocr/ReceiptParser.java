package com.backend.kvitt.ocr;

import com.backend.kvitt.receipt.ReceiptItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ReceiptParser {

    /*
     * Date formats:
     *
     * 13.03.24 13:56
     * 13.03.2024 13:56
     */
    private static final Pattern DATE_PATTERN =
            Pattern.compile(
                    "\\b(\\d{2}\\.\\d{2}\\.\\d{2,4})\\s+\\d{2}:\\d{2}\\b"
            );

    /*
     * Item pattern.
     *
     * The important part is:
     *
     * PRODUCT NAME ... 15% PRICE
     *
     * Examples:
     *
     * FISKEGRATENG FAMILIENS _ 15% 54, 90
     * TRØNDERFAR 170G GRILSTA _ 15% 64 , 40
     * PHILADELPHIA LAKTOSEFRI — 15% 29,90
     * HAMBURGER 8X100G GRILST — 15% 139,00
     *
     * OCR garbage AFTER the price is allowed.
     */
    private static final Pattern ITEM_PATTERN =
            Pattern.compile(
                    "^(.+?)\\s+\\d{1,2}\\s*%\\s*(\\d{1,4})\\s*[,\\.]\\s*(\\d{2}).*$"
            );

    /*
     * Price pattern used for totals.
     */
    private static final Pattern PRICE_PATTERN =
            Pattern.compile(
                    "(\\d{1,4})\\s*[,\\.]\\s*(\\d{2})"
            );

    /*
     * VAT percentage.
     */
    private static final Pattern VAT_PATTERN =
            Pattern.compile(
                    "(?i)\\b\\d{1,2}\\s*%"
            );

    /*
     * Lines that clearly aren't products.
     */
    private static final List<String> IGNORED_LINES = List.of(
            "Salgskvittering",
            "Salaskvittering",
            "ORG.NR",
            "Foretaksregisteret",
            "HILLERENVEIEN",
            "Kvitt",
            "OperNr",
            "Serienr",
            "TRUMF",
            "REGISTRERT",
            "Sum",
            "BANK",
            "MVA",
            "Grunnlag"
    );

    public OcrResponse parse(String rawText) {

        if (rawText == null || rawText.isBlank()) {
            return new OcrResponse(
                    null,
                    null,
                    null,
                    List.of(),
                    rawText
            );
        }

        String merchant = extractMerchant(rawText);
        String date = extractDate(rawText);
        Double total = extractTotal(rawText);
        List<ReceiptItem> items = extractItems(rawText);

        return new OcrResponse(
                merchant,
                date,
                total,
                items,
                rawText
        );
    }

    /**
     * Extract merchant name.
     *
     * Example:
     *
     * SAE KIWI 847 HILLEREN aagaye J / 5
     *
     * becomes:
     *
     * KIWI 847 HILLEREN
     */
    private String extractMerchant(String text) {

        String[] lines = text.split("\\R");

        for (String rawLine : lines) {

            String line = cleanLine(rawLine);

            if (line.isBlank()) {
                continue;
            }

            String upper = line.toUpperCase();

            int kiwiIndex = upper.indexOf("KIWI");

            if (kiwiIndex < 0) {
                continue;
            }

            line = line.substring(kiwiIndex);

            /*
             * Remove obvious OCR garbage after merchant.
             */
            line = line.replaceAll(
                    "(?i)\\s+(aagaye|if|if\"|E|J|/).*$",
                    ""
            );

            line = line.replaceAll(
                    "[^\\p{L}\\p{N}\\s&.-]",
                    " "
            );

            line = line.replaceAll(
                    "\\s{2,}",
                    " "
            );

            return line.trim();
        }

        return null;
    }

    /**
     * Extract receipt date.
     */
    private String extractDate(String text) {

        Matcher matcher = DATE_PATTERN.matcher(text);

        if (matcher.find()) {
            return matcher.group(1);
        }

        return null;
    }

    /**
     * Extract receipt total.
     *
     * Priority:
     *
     * 1. Sum ... varer
     * 2. BANK
     * 3. TOTAL
     */
    private Double extractTotal(String text) {

        String[] lines = text.split("\\R");

        /*
         * First:
         *
         * Sum 12 varer 630 , 90
         */
        for (String rawLine : lines) {

            String line = cleanLine(rawLine);
            String lower = line.toLowerCase();

            if (lower.contains("sum")
                    && lower.contains("varer")) {

                Double price = extractLastPrice(line);

                if (price != null) {
                    return price;
                }
            }
        }

        /*
         * Second:
         *
         * BANK 630,90
         */
        for (String rawLine : lines) {

            String line = cleanLine(rawLine);

            if (line.toUpperCase().contains("BANK")) {

                Double price = extractLastPrice(line);

                if (price != null) {
                    return price;
                }
            }
        }

        /*
         * Third:
         *
         * TOTAL 630,90
         */
        for (String rawLine : lines) {

            String line = cleanLine(rawLine);

            if (line.toUpperCase().contains("TOTAL")) {

                Double price = extractLastPrice(line);

                if (price != null) {
                    return price;
                }
            }
        }

        return null;
    }

    /**
     * Extract receipt items.
     *
     * IMPORTANT:
     *
     * We ONLY accept lines containing:
     *
     * VAT percentage -> price
     *
     * Example:
     *
     * HAMBURGER 8X100G GRILST — 15% 139,00 uæ&å
     *
     * becomes:
     *
     * name = HAMBURGER 8X100G GRILST
     * price = 139.00
     *
     * Lines without VAT + price are ignored.
     */
    private List<ReceiptItem> extractItems(String text) {

        List<ReceiptItem> items = new ArrayList<>();

        String[] lines = text.split("\\R");

        for (String rawLine : lines) {

            String line = cleanLine(rawLine);

            if (line.isBlank()) {
                continue;
            }

            /*
             * Ignore metadata first.
             */
            if (containsMetadata(line)
                    || isIgnoredLine(line)) {
                continue;
            }

            /*
             * Match:
             *
             * PRODUCT ... 15% PRICE
             */
            Matcher matcher = ITEM_PATTERN.matcher(line);

            if (!matcher.matches()) {
                continue;
            }

            /*
             * Group 1:
             *
             * Product name BEFORE 15%.
             */
            String productName =
                    matcher.group(1).trim();

            /*
             * Group 2 + 3:
             *
             * Price AFTER 15%.
             */
            BigDecimal price = parsePrice(
                    matcher.group(2),
                    matcher.group(3)
            );

            /*
             * Remove VAT just in case it somehow ended
             * up in the product name.
             */
            productName = removeVat(productName);

            /*
             * Clean OCR garbage.
             */
            productName = cleanProductName(productName);

            /*
             * Validate final product name.
             */
            if (!isValidProductName(productName)) {
                continue;
            }

            ReceiptItem item = new ReceiptItem();

            item.setName(productName);
            item.setQuantity(BigDecimal.ONE);
            item.setPrice(price);

            items.add(item);
        }

        return items;
    }

    /**
     * Extract the last price from a line.
     *
     * Used for totals only.
     */
    private Double extractLastPrice(String line) {

        Matcher matcher = PRICE_PATTERN.matcher(line);

        Double lastPrice = null;

        while (matcher.find()) {

            lastPrice = parsePrice(
                    matcher.group(1),
                    matcher.group(2)
            ).doubleValue();
        }

        return lastPrice;
    }

    /**
     * Convert:
     *
     * 54 + 90
     *
     * into:
     *
     * 54.90
     */
    private BigDecimal parsePrice(
            String whole,
            String decimals
    ) {

        return new BigDecimal(
                whole + "." + decimals
        );
    }

    /**
     * Remove VAT percentage from product name.
     */
    private String removeVat(String name) {

        return VAT_PATTERN
                .matcher(name)
                .replaceAll(" ")
                .trim();
    }

    /**
     * Clean OCR artifacts from product names.
     */
    private String cleanProductName(String name) {

        String cleaned = name;

        /*
         * Remove leading non-letter/non-number characters.
         */
        cleaned = cleaned.replaceAll(
                "^[^\\p{L}\\p{N}]+",
                ""
        );

        /*
         * Replace OCR separators.
         */
        cleaned = cleaned.replaceAll(
                "[—–|_]+",
                " "
        );

        /*
         * Remove strange OCR punctuation.
         */
        cleaned = cleaned.replaceAll(
                "[{}\\[\\]<>~`^]+",
                " "
        );

        /*
         * Remove common OCR prefix garbage.
         *
         * N O — FISKEGRATENG
         * S — TRØNDERFAR
         * SM — PHILADELPHIA
         */
        cleaned = cleaned.replaceFirst(
                "^(?:[A-ZÅÆØ]\\s+){1,3}",
                ""
        );

        /*
         * Remove isolated OCR tokens at the beginning.
         */
        cleaned = cleaned.replaceFirst(
                "^(?:[A-ZÅÆØ]{1,2}\\s+)+(?=[A-ZÅÆØ])",
                ""
        );

        /*
         * Normalize whitespace.
         */
        cleaned = cleaned.replaceAll(
                "\\s{2,}",
                " "
        );

        /*
         * Remove punctuation at beginning.
         */
        cleaned = cleaned.replaceAll(
                "^[^\\p{L}\\p{N}]+",
                ""
        );

        /*
         * Remove punctuation at end.
         */
        cleaned = cleaned.replaceAll(
                "[^\\p{L}\\p{N}]+$",
                ""
        );

        return cleaned.trim();
    }

    /**
     * Determine whether a line contains metadata.
     */
    private boolean containsMetadata(String line) {

        String upper = line.toUpperCase();

        return upper.contains("ORG.NR")
                || upper.contains("FORETAKSREGISTERET")
                || upper.contains("KASSE")
                || upper.contains("KVITT")
                || upper.contains("OPERNR")
                || upper.contains("SERIENR")
                || upper.contains("TRUMF")
                || upper.contains("GRUNNLAG")
                || upper.contains("MVA");
    }

    /**
     * Determine whether a line should be ignored.
     */
    private boolean isIgnoredLine(String line) {

        for (String ignored : IGNORED_LINES) {

            if (line.toLowerCase()
                    .contains(ignored.toLowerCase())) {

                return true;
            }
        }

        return false;
    }

    /**
     * Basic product-name validation.
     */
    private boolean isValidProductName(String name) {

        if (name == null || name.length() < 3) {
            return false;
        }

        /*
         * Must contain at least one letter.
         */
        if (!name.matches(".*\\p{L}.*")) {
            return false;
        }

        /*
         * At least three letters.
         */
        long letters = name.chars()
                .filter(Character::isLetter)
                .count();

        if (letters < 3) {
            return false;
        }

        /*
         * Reject obvious metadata.
         */
        String upper = name.toUpperCase();

        return !upper.equals("BANK")
                && !upper.equals("SUM")
                && !upper.contains("VARER");
    }

    /**
     * General OCR line cleanup.
     */
    private String cleanLine(String line) {

        return line
                .replace('\u0000', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }
}