package com.backend.receiptservice.ocr.parser;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.OcrPatterns;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ItemParser {

    private static final Logger log =
            LoggerFactory.getLogger(ItemParser.class);

    private final ItemCategorizer categorizer;

    private static final Pattern MULTIPLEX_PATTERN =
            Pattern.compile("(?i)(?:[X×]\\s*(\\d{1,2})|(\\d{1,2})\\s*[X×]|(\\d{1,2})\\s*-?\\s*PK)");

    public ItemParser(ItemCategorizer categorizer) {
        this.categorizer = categorizer;
    }

    public List<ReceiptItem> parse(String text) {

        List<ReceiptItem> items = new ArrayList<>();
        String[] lines = text.split("\\R");

        for (int i = 0; i < lines.length; i++) {

            String cleaned = lines[i].trim();

            if (cleaned.isBlank()) {
                continue;
            }

            String upper = cleaned.toUpperCase(Locale.ROOT);

            Matcher weightMatcher = OcrPatterns.WEIGHT_DETAIL.matcher(cleaned);

            if (weightMatcher.find()) {
                updatePreviousItem(items, weightMatcher);
                continue;
            }

            if (isMetadataLine(upper)) {
                log.debug("Ignoring receipt metadata line: {}", cleaned);
                continue;
            }

            Matcher amountMatcher = OcrPatterns.AMOUNT.matcher(cleaned);

            if (!amountMatcher.find()) {
                continue;
            }

            BigDecimal price = parseAmount(amountMatcher.group(1));

            if (price == null) {
                continue;
            }

            String rawItemName = extractItemName(cleaned, amountMatcher);

            if (!isValidItemName(rawItemName)) {
                continue;
            }

            BigDecimal nextLinePantQty = lookaheadPantQuantity(lines, i + 1);

            BigDecimal quantity = extractQuantity(rawItemName, price, nextLinePantQty);
            String cleanedItemName = cleanName(rawItemName);

            ReceiptItem item = new ReceiptItem();

            item.setQuantity(quantity);
            item.setName(cleanedItemName);
            item.setPrice(price);
            item.setCategory(categorizer.categorize(cleanedItemName));

            items.add(item);

            if (shouldAutoGeneratePant(cleanedItemName, quantity, nextLinePantQty)) {
                ReceiptItem autoPant = new ReceiptItem();
                autoPant.setQuantity(quantity);
                autoPant.setName("Pant");
                autoPant.setPrice(new BigDecimal("2.00").multiply(quantity));
                autoPant.setCategory(categorizer.categorize("Pant"));
                items.add(autoPant);
                log.info("Auto-generated Pant for single item: {} (Qty: {})", cleanedItemName, quantity);
            }
        }

        log.info("OCR ITEMS FOUND: {}", items.size());

        return items;
    }

    private boolean shouldAutoGeneratePant(String itemName, BigDecimal quantity, BigDecimal nextLinePantQty) {
        String upper = itemName.toUpperCase(Locale.ROOT);

        if (upper.contains("PANT") || nextLinePantQty != null) {
            return false;
        }

        boolean isPantableItem = upper.contains("BX") || upper.contains("BOKS")
                || upper.contains("0,5L") || upper.contains("0,33L")
                || upper.contains("FLASKE") || upper.contains("CAN");

        return isPantableItem && quantity.compareTo(BigDecimal.ONE) == 0;
    }

    private BigDecimal lookaheadPantQuantity(String[] lines, int nextIndex) {
        if (nextIndex >= lines.length) {
            return null;
        }

        String nextLine = lines[nextIndex].trim().toUpperCase(Locale.ROOT);
        if (nextLine.contains("PANT")) {
            Matcher matcher = OcrPatterns.AMOUNT.matcher(nextLine);
            if (matcher.find()) {
                BigDecimal pantAmount = parseAmount(matcher.group(1));
                if (pantAmount != null) {
                    if (pantAmount.remainder(new BigDecimal("2.00")).compareTo(BigDecimal.ZERO) == 0) {
                        return pantAmount.divide(new BigDecimal("2.00"), 0, RoundingMode.HALF_UP);
                    } else if (pantAmount.remainder(new BigDecimal("3.00")).compareTo(BigDecimal.ZERO) == 0) {
                        return pantAmount.divide(new BigDecimal("3.00"), 0, RoundingMode.HALF_UP);
                    }
                }
            }
        }
        return null;
    }

    private BigDecimal extractQuantity(String name, BigDecimal price, BigDecimal nextLinePantQty) {
        String upper = name.toUpperCase(Locale.ROOT);

        if (upper.contains("PANT")) {
            if (price.remainder(new BigDecimal("2.00")).compareTo(BigDecimal.ZERO) == 0) {
                return price.divide(new BigDecimal("2.00"), 0, RoundingMode.HALF_UP);
            } else if (price.remainder(new BigDecimal("3.00")).compareTo(BigDecimal.ZERO) == 0) {
                return price.divide(new BigDecimal("3.00"), 0, RoundingMode.HALF_UP);
            }
        }

        if (nextLinePantQty != null && nextLinePantQty.compareTo(BigDecimal.ONE) > 0) {
            return nextLinePantQty;
        }

        Matcher multiMatcher = MULTIPLEX_PATTERN.matcher(name);
        if (multiMatcher.find()) {
            String qtyStr = multiMatcher.group(1) != null ? multiMatcher.group(1)
                    : (multiMatcher.group(2) != null ? multiMatcher.group(2) : multiMatcher.group(3));
            try {
                return new BigDecimal(qtyStr);
            } catch (NumberFormatException ignored) {}
        }

        if ((upper.contains("BX") || upper.contains("LITE") || upper.contains("ØL") || upper.contains("PILS"))
                && price.compareTo(new BigDecimal("120.00")) > 0) {

            BigDecimal estimatedSinglePrice = price.divide(new BigDecimal("6"), 2, RoundingMode.HALF_UP);
            if (estimatedSinglePrice.compareTo(new BigDecimal("20.00")) >= 0
                    && estimatedSinglePrice.compareTo(new BigDecimal("45.00")) <= 0) {
                return new BigDecimal("6");
            }
        }

        return BigDecimal.ONE;
    }

    private String cleanName(String name) {
        String cleaned = name;

        cleaned = cleaned.replaceAll("^[\\(\\)\\[\\]\\:\\!\\|\\;\\'\\/\\>\\<\\.\\,\\-\\+j\\s0-9]+", "");

        cleaned = MULTIPLEX_PATTERN.matcher(cleaned).replaceAll("");

        return cleaned.replaceAll("\\s+", " ").trim();
    }

    private void updatePreviousItem(
            List<ReceiptItem> items,
            Matcher matcher
    ) {

        if (items.isEmpty()) {
            return;
        }

        BigDecimal quantity = parseQuantity(matcher.group(1));

        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        ReceiptItem previousItem = items.get(items.size() - 1);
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

        String itemName = line.substring(0, amountMatcher.start());

        itemName = itemName.replaceAll("^[\\:\\!\\|\\;\\'\\/\\>\\<\\.\\,\\-\\+j\\s]+", "");

        itemName = itemName.replaceAll("^(?:[a-zA-Z]\\s+)+", "");

        itemName = itemName
                .replaceFirst("(?i)\\s*[-—–]?\\s*(?:0|15|25)\\s*%?\\s*$", "")
                .replaceFirst("(?i)\\s*[-—–]?\\s*(?:0|15|25)2\\s*$", "")
                .trim();

        return itemName.replaceAll("\\s+", " ").trim();
    }

    private boolean isValidItemName(String itemName) {

        if (itemName.length() < 2) {
            return false;
        }

        if (!itemName.matches(".*[A-Za-zÆØÅæøå].*")) {
            return false;
        }

        String upper = itemName.toUpperCase(Locale.ROOT);

        return !isMetadataLikeItem(upper);
    }

    private boolean isMetadataLine(String upper) {

        return upper.contains("SUM ")
                || upper.contains("SUM\t")
                || upper.startsWith("SUM")
                || upper.contains("TOTAL")
                || upper.contains("AMOUNT")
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
                || upper.contains("GRUNNLAG")
                || upper.contains("PURCHASE")
                || upper.contains("APPROVED")
                || upper.contains("VELKOMMEN")
                || upper.contains("HANDEL")
                || upper.contains("CONTACTLESS")
                || upper.contains("MASTERCARD")
                || upper.contains("VISA");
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
                || upper.contains("TOTAL")
                || upper.contains("AMOUNT")
                || upper.contains("SUBTOTA")
                || upper.contains("SUBTOTAL")
                || upper.contains("GRUNNLAG")
                || upper.contains("PURCHASE")
                || upper.contains("APPROVED")
                || upper.contains("VELKOMMEN")
                || upper.contains("HANDEL");
    }

    private BigDecimal parseQuantity(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return new BigDecimal(value.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            log.warn("Could not parse quantity: '{}'", value);
            return null;
        }
    }

    private BigDecimal parseAmount(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            String normalized = value.trim().replace(" ", "");

            if (normalized.contains(",") && normalized.contains(".")) {
                if (normalized.lastIndexOf(',') > normalized.lastIndexOf('.')) {
                    normalized = normalized.replace(".", "").replace(",", ".");
                } else {
                    normalized = normalized.replace(",", "");
                }
            } else if (normalized.contains(",")) {
                normalized = normalized.replace(",", ".");
            } else if (normalized.contains(".")) {
                int decimalPosition = normalized.lastIndexOf('.');
                int digitsAfterDecimal = normalized.length() - decimalPosition - 1;
                if (digitsAfterDecimal != 2) {
                    normalized = normalized.replace(".", "");
                }
            }

            return new BigDecimal(normalized);

        } catch (NumberFormatException e) {
            log.warn("Could not parse amount: '{}'", value);
            return null;
        }
    }
}