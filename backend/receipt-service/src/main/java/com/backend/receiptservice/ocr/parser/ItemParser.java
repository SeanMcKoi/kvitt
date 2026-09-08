package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.OcrPatterns;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;

public class ItemParser {

    private static final Logger log =
            LoggerFactory.getLogger(ItemParser.class);

    private final ItemCategorizer categorizer;

    public ItemParser(ItemCategorizer categorizer) {
        this.categorizer = categorizer;
    }

    public List<ReceiptItem> parse(String text) {

        List<ReceiptItem> items =
                new ArrayList<>();

        for (String line : text.split("\\R")) {

            String cleaned = line.trim();

            if (cleaned.isBlank()) {
                continue;
            }

            String upper =
                    cleaned.toUpperCase(Locale.ROOT);

            // Weighted product detail
            Matcher weightMatcher =
                    OcrPatterns.WEIGHT_DETAIL.matcher(cleaned);

            if (weightMatcher.find()) {

                updatePreviousItem(
                        items,
                        weightMatcher
                );

                continue;
            }

            // Metadata
            if (isMetadataLine(upper)) {

                log.debug(
                        "Ignoring receipt metadata line: {}",
                        cleaned
                );

                continue;
            }

            // Price
            Matcher amountMatcher =
                    OcrPatterns.AMOUNT.matcher(cleaned);

            if (!amountMatcher.find()) {
                continue;
            }

            BigDecimal price =
                    parseAmount(
                            amountMatcher.group(1)
                    );

            if (price == null) {
                continue;
            }

            String itemName =
                    extractItemName(
                            cleaned,
                            amountMatcher
                    );

            if (!isValidItemName(itemName)) {
                continue;
            }

            ReceiptItem item =
                    new ReceiptItem();

            item.setQuantity(BigDecimal.ONE);
            item.setName(itemName);
            item.setPrice(price);
            item.setCategory(
                    categorizer.categorize(itemName)
            );

            items.add(item);
        }

        log.info(
                "OCR ITEMS FOUND: {}",
                items.size()
        );

        return items;
    }

    private void updatePreviousItem(
            List<ReceiptItem> items,
            Matcher matcher
    ) {

        if (items.isEmpty()) {
            return;
        }

        BigDecimal quantity =
                parseQuantity(
                        matcher.group(1)
                );

        if (quantity == null
                || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        ReceiptItem previousItem =
                items.get(items.size() - 1);

        previousItem.setQuantity(quantity);

        log.debug(
                "Updated weighted item '{}' quantity to {}",
                previousItem.getName(),
                quantity
        );
    }

    private String extractItemName(
            String line,
            Matcher amountMatcher
    ) {

        String itemName =
                line.substring(
                        0,
                        amountMatcher.start()
                );

        itemName =
                itemName
                        .replaceFirst(
                                "^\\s*[-—–|]+\\s*",
                                ""
                        )
                        .replaceFirst(
                                "^\\s*[A-Za-z0-9ÆØÅæøå]{1,2}\\s*[-—–|]\\s*",
                                ""
                        )
                        .replaceFirst(
                                "^\\s*[A-Za-z0-9ÆØÅæøå]{1,2}\\s+",
                                ""
                        )
                        .trim();

        // Remove VAT information
        itemName =
                itemName
                        .replaceFirst(
                                "(?i)\\s*[-—–]?\\s*(?:15|25)\\s*%?\\s*$",
                                ""
                        )
                        .replaceFirst(
                                "(?i)\\s*[-—–]?\\s*(?:15|25)2\\s*$",
                                ""
                        )
                        .trim();

        return itemName
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean isValidItemName(String itemName) {

        if (itemName.length() < 3) {
            return false;
        }

        if (!itemName.matches(
                ".*[A-Za-zÆØÅæøå].*"
        )) {
            return false;
        }

        String upper =
                itemName.toUpperCase(Locale.ROOT);

        return !isMetadataLikeItem(upper);
    }

    private boolean isMetadataLine(String upper) {

        return upper.contains("SUM ")
                || upper.contains("BANK")
                || upper.contains("TRUMF")
                || upper.contains("BETALING")
                || upper.contains("MVA")
                || upper.contains("ORG.NR")
                || upper.contains("KASSE")
                || upper.contains("KVITT:")
                || upper.contains("SERIENR")
                || upper.contains("OPERNR")
                || upper.contains("FORETAKSREGISTERET")
                || upper.contains("SALGSKVITTERING")
                || upper.contains("SUBTOTA")
                || upper.contains("SUBTOTAL")
                || upper.contains("GRUNNLAG");
    }

    private boolean isMetadataLikeItem(String upper) {

        return upper.contains("KASSE")
                || upper.contains("SERIENR")
                || upper.contains("OPER")
                || upper.contains("KVITT")
                || upper.contains("ORG.NR")
                || upper.contains("BANK")
                || upper.contains("BETALING")
                || upper.contains("TRUMF")
                || upper.contains("MVA")
                || upper.contains("SUM")
                || upper.contains("SUBTOTA")
                || upper.contains("SUBTOTAL")
                || upper.contains("GRUNNLAG");
    }

    private BigDecimal parseQuantity(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            return new BigDecimal(
                    value
                            .trim()
                            .replace(",", ".")
            );

        } catch (NumberFormatException e) {

            log.warn(
                    "Could not parse quantity: '{}'",
                    value
            );

            return null;
        }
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