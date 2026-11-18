package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.model.OcrResponse;
import com.backend.receiptservice.receipt.ReceiptItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NorgesGruppenStrategy implements ReceiptParsingStrategy {

    private final ItemCategorizer categorizer;

    public NorgesGruppenStrategy(ItemCategorizer categorizer) {
        this.categorizer = categorizer;
    }

    // Matches item name, optional tax rate, and price (standard comma/dot or 3-5 digit integer)
    private static final Pattern ITEM_PATTERN = Pattern.compile(
            "^(.*?)(?:\\s+(\\d{1,2}%?))?\\s+(\\d{1,3}[.,,\\s]\\d{2}|\\d{3,5})\\s*(?:[iIaA1%L]|\\(\\w\\))?[\\s:;\"'\\-]*$"
    );

    // Extracts quantity indicators like 'X6', '6X', or '2 STK'
    private static final Pattern QTY_PATTERN = Pattern.compile("(?i)\\b(?:X(\\d+)|(\\d+)X|(\\d+)\\s*STK)\\b");

    @Override
    public boolean supports(String merchant) {
        if (merchant == null) return false;
        String m = merchant.toUpperCase(Locale.ROOT);
        return m.contains("KIWI") || m.contains("MENY") || m.contains("SPAR") || m.contains("JOKER");
    }

    @Override
    public OcrResponse parse(String rawText, String merchant) {
        String location = parseLocation(rawText);
        LocalDate date = parseDate(rawText);
        BigDecimal total = parseTotal(rawText);
        List<ReceiptItem> items = parseItems(rawText);

        List<String> warnings = new ArrayList<>();
        if (date == null) warnings.add("Kunne ikke finne dato.");
        if (total == null) warnings.add("Kunne ikke finne totalbeløp.");
        if (items.isEmpty()) warnings.add("Kunne ikke finne noen varelinjer.");

        return new OcrResponse(merchant, location, date, total, items, rawText, warnings);
    }

    private List<ReceiptItem> parseItems(String rawText) {
        List<ReceiptItem> items = new ArrayList<>();
        String[] lines = rawText.split("\\R");
        boolean inItems = false;

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isBlank()) continue;
            String upper = line.toUpperCase(Locale.ROOT);

            // Skip store header metadata
            if (upper.contains("TLF") || upper.contains("ORG.NR") || upper.contains("FORETAKSREGISTERET")) {
                continue;
            }

            if (!inItems) {
                if (upper.contains("OPERNR") || upper.contains("SERIENR")) {
                    inItems = true;
                }
                continue;
            }

            // Boundary check for receipt totals
            if (upper.contains("SUM ") || upper.startsWith("SUM") || upper.contains("BANK")
                    || upper.contains("MVA%") || upper.startsWith("TOTAL") || upper.contains("TOTALT")
                    || upper.contains("GRUNNLAG")) {
                break;
            }

            Matcher matcher = ITEM_PATTERN.matcher(line);
            if (matcher.find()) {
                String rawName = matcher.group(1).trim();
                String rawPrice = matcher.group(3);
                BigDecimal price = parseAmount(rawPrice);

                if (price == null || price.compareTo(new BigDecimal("999.00")) > 0) continue;

                String cleanName = cleanName(rawName);

                // --- PANT LOGIC (AS SEPARATE ITEM) ---
                if (isPantLine(cleanName)) {
                    ReceiptItem pantItem = new ReceiptItem();
                    pantItem.setName("+ Pant");
                    pantItem.setPrice(price);
                    pantItem.setQuantity(BigDecimal.ONE);
                    pantItem.setCategory(categorizer.categorize("+ Pant"));
                    items.add(pantItem);
                    continue;
                }

                // --- QUANTITY LOGIC ---
                BigDecimal quantity = extractQuantity(rawName);

                if (cleanName.length() >= 2) {
                    ReceiptItem item = new ReceiptItem();
                    item.setName(cleanName);
                    item.setPrice(price);
                    item.setQuantity(quantity);
                    item.setCategory(categorizer.categorize(cleanName));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private boolean isPantLine(String cleanName) {
        String upper = cleanName.toUpperCase(Locale.ROOT);
        return upper.equals("PANT") || upper.equals("+ PANT") || upper.endsWith("+ PANT") || upper.startsWith("PANT ");
    }

    private BigDecimal extractQuantity(String rawName) {
        Matcher qtyMatcher = QTY_PATTERN.matcher(rawName);
        if (qtyMatcher.find()) {
            String qStr = qtyMatcher.group(1) != null ? qtyMatcher.group(1) :
                    qtyMatcher.group(2) != null ? qtyMatcher.group(2) : qtyMatcher.group(3);
            if (qStr != null) {
                try {
                    return new BigDecimal(qStr);
                } catch (Exception ignored) {}
            }
        }
        return BigDecimal.ONE;
    }

    private String cleanName(String name) {
        return name
                // Strip leading OCR noise and single-letter/symbol prefix artifacts (e.g., 'j ! ', 'i ', 'a8 ')
                .replaceAll("^(?i)[a-z0-9]{1,2}[\\s!|;,\\-]+", "")
                // Strip leading non-alphanumeric noise except '+'
                .replaceAll("^[^a-zA-Z0-9æøåÆØÅ+]+", "")
                // Strip leading single letters before Pant (e.g. 'A + Pant' -> '+ Pant')
                .replaceAll("^[a-zA-Z]\\s+(?=\\+?\\s*PANT)", "")
                // Remove trailing tax rates like '15%', '25%', or standalone numbers at line end
                .replaceAll("(?i)\\b(15%?|25%?|12%?|0%?)\\b$", "")
                // Remove trailing non-alphanumeric symbols
                .replaceAll("[^a-zA-Z0-9æøåÆØÅ]+$", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private BigDecimal parseAmount(String val) {
        if (val == null) return null;
        try {
            String sanitized = val.replaceAll("\\s+", "").replace(",", ".");
            // Soft check: insert decimal point before last 2 digits for integers without commas (e.g. "2700" -> "27.00")
            if (!sanitized.contains(".") && sanitized.length() >= 3 && sanitized.length() <= 5) {
                sanitized = sanitized.substring(0, sanitized.length() - 2) + "." + sanitized.substring(sanitized.length() - 2);
            }
            return new BigDecimal(sanitized);
        } catch (Exception e) {
            return null;
        }
    }

    private String parseLocation(String rawText) {
        Pattern pattern = Pattern.compile("(?i)(?:KIWI|MENY|SPAR|JOKER)[ \\t]+\\d{1,4}[ \\t]+([A-ZÆØÅæøå][A-ZÆØÅæøå \\t]{2,29})");
        Matcher matcher = pattern.matcher(rawText);
        return matcher.find() ? matcher.group(1).replaceAll("\\s+", " ").trim() : null;
    }

    private LocalDate parseDate(String rawText) {
        Pattern pattern = Pattern.compile("(\\d{2})[.,\\-](\\d{2})[.,\\-](\\d{2,4})");
        Matcher matcher = pattern.matcher(rawText);
        if (matcher.find()) {
            try {
                int d = Integer.parseInt(matcher.group(1));
                int m = Integer.parseInt(matcher.group(2));
                int y = Integer.parseInt(matcher.group(3));
                if (y < 100) y += 2000;
                return LocalDate.of(y, m, d);
            } catch (Exception ignored) {}
        }
        return null;
    }

    private BigDecimal parseTotal(String rawText) {
        Pattern pattern = Pattern.compile("(?i)(?:SUM|TOTAL|BANK|TOTAL AMOUNT).*?(\\d{1,4}[.,\\s]\\s*\\d{2})");
        Matcher matcher = pattern.matcher(rawText);
        return matcher.find() ? parseAmount(matcher.group(1)) : null;
    }
}