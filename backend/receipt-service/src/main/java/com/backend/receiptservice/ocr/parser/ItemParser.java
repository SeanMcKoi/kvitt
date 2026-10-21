package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.MultiBuyLine;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ItemParser {

    private static final Logger log = LoggerFactory.getLogger(ItemParser.class);
    private final ItemCategorizer categorizer;

    // Matches prices with standard decimals OR 3-5 digit integers (missing comma),
    // allowance for tax letters/flags, and arbitrary trailing OCR noise like ':' or '-'
    private static final Pattern END_PRICE_PATTERN = Pattern.compile(
            "(\\d{1,3}[.,,\\s]\\d{2}|\\d{3,5})\\s*(?:[iIaA1%]|\\(\\w\\))?[\\s:;\"'\\-]*$"
    );

    public ItemParser(ItemCategorizer categorizer) {
        this.categorizer = categorizer;
    }

    public List<ReceiptItem> parse(String text) {
        List<ReceiptItem> items = new ArrayList<>();
        if (text == null || text.isBlank()) return items;

        String[] lines = text.split("\\R");

        for (String rawLine : lines) {
            String cleaned = rawLine.trim();
            if (cleaned.isBlank()) continue;

            String upper = cleaned.toUpperCase(Locale.ROOT);

            // Stop when reaching total / VAT section
            if (isSummaryBoundary(upper)) {
                break;
            }

            // Skip metadata/header lines
            if (isMetadataHeader(upper)) {
                continue;
            }

            if (MultiBuyLine.applyToLastItem(cleaned, items)) {
                continue;
            }

            Matcher matcher = END_PRICE_PATTERN.matcher(cleaned);
            if (matcher.find()) {
                BigDecimal price = parseAmount(matcher.group(1));

                // Reject non-item amounts like phone numbers or totals > 999 kr
                if (price == null || price.compareTo(new BigDecimal("999.00")) > 0) {
                    continue;
                }

                String rawName = cleaned.substring(0, matcher.start()).trim();
                String cleanName = sanitizeName(rawName);

                // Deposit is its own item, as in the other parsers, so it doesn't inflate the drink's unit price
                if (cleanName.equalsIgnoreCase("+ PANT") || cleanName.equalsIgnoreCase("PANT")) {
                    ReceiptItem pant = new ReceiptItem();
                    pant.setName("+ Pant");
                    pant.setPrice(price);
                    pant.setQuantity(BigDecimal.ONE);
                    pant.setCategory(categorizer.categorize("+ Pant"));
                    items.add(pant);
                    continue;
                }

                if (isValidItemName(cleanName)) {
                    ReceiptItem item = new ReceiptItem();
                    item.setName(cleanName);
                    item.setPrice(price);
                    item.setQuantity(BigDecimal.ONE);
                    item.setCategory(categorizer.categorize(cleanName));

                    items.add(item);
                }
            }
        }

        log.info("OCR ITEMS FOUND: {}", items.size());
        return items;
    }

    private boolean isSummaryBoundary(String upper) {
        return upper.contains("VARER") || upper.contains("SUM ")
                || upper.startsWith("SUM") || upper.contains("BANK")
                || upper.contains("MVA%") || upper.contains("TOTALT")
                || upper.contains("GRUNNLAG");
    }

    private boolean isMetadataHeader(String upper) {
        return upper.contains("SALGSKVITTERIN") || upper.contains("ORG.NR")
                || upper.contains("TLF") || upper.contains("FORETAKSREGIS")
                || upper.contains("KASSE") || upper.contains("OPER")
                || upper.contains("SERIENR") || upper.contains("KVITT");
    }

    private String sanitizeName(String name) {
        return name
                // Strip leading non-alphanumeric OCR trash like ';', ',', '|', '-'
                .replaceAll("^[^a-zA-Z0-9æøåÆØÅ]+", "")
                // Remove trailing tax percentages like '15%', '25%', or standalone '15' / '25' at line end
                .replaceAll("(?i)\\b(15%?|25%?|12%?)\\b$", "")
                // Strip trailing non-alphanumeric symbols
                .replaceAll("[^a-zA-Z0-9æøåÆØÅ]+$", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean isValidItemName(String name) {
        if (name.length() < 2) return false;
        int letters = 0;
        for (char c : name.toCharArray()) {
            if (Character.isLetter(c)) letters++;
        }
        return letters >= 2;
    }

    private BigDecimal parseAmount(String val) {
        if (val == null) return null;
        try {
            String sanitized = val.replaceAll("\\s+", "").replace(",", ".");
            // Converts 3-5 digit integers missing decimal points (e.g. "615" -> "6.15", "540" -> "5.40")
            if (!sanitized.contains(".") && sanitized.length() >= 3 && sanitized.length() <= 5) {
                sanitized = sanitized.substring(0, sanitized.length() - 2) + "." + sanitized.substring(sanitized.length() - 2);
            }
            return new BigDecimal(sanitized);
        } catch (Exception e) {
            return null;
        }
    }
}