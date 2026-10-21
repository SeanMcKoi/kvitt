package com.backend.receiptservice.ocr.strategy;

import com.backend.receiptservice.ocr.ItemCategorizer;
import com.backend.receiptservice.ocr.MultiBuyLine;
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
public class Rema1000Strategy implements ReceiptParsingStrategy {

    private final ItemCategorizer categorizer;

    public Rema1000Strategy(ItemCategorizer categorizer) {
        this.categorizer = categorizer;
    }

    private static final Pattern ITEM_PATTERN = Pattern.compile(
            "^(.*?)(?:\\s+(\\d{1,2}%))?\\s+(\\d{1,4}[.,\\s]\\s*\\d{2})$"
    );

    @Override
    public boolean supports(String merchant) {
        if (merchant == null) return false;
        String m = merchant.toUpperCase(Locale.ROOT);
        return m.contains("REMA") || m.contains("SEMA") || m.contains("REYA");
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

        return new OcrResponse("REMA 1000", location, date, total, items, rawText, warnings);
    }

    private List<ReceiptItem> parseItems(String rawText) {
        List<ReceiptItem> items = new ArrayList<>();
        String[] lines = rawText.split("\\R");
        boolean inItems = false;

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isBlank()) continue;
            String upper = line.toUpperCase(Locale.ROOT);

            if (!inItems) {
                if (upper.contains("KASSE") || upper.contains("SERIENR") || upper.contains("VITT")) {
                    inItems = true;
                }
                continue;
            }

            if (upper.contains("VARER") || upper.contains("BANK") || upper.contains("MVA%")) {
                break;
            }

            if (MultiBuyLine.applyToLastItem(line, items)) {
                continue;
            }

            Matcher matcher = ITEM_PATTERN.matcher(line);
            if (matcher.find()) {
                String rawName = matcher.group(1).trim();
                BigDecimal price = parseAmount(matcher.group(3));

                if (price == null || price.compareTo(new BigDecimal("999.00")) > 0) continue;

                String cleanName = cleanName(rawName);
                if (cleanName.length() >= 2) {
                    ReceiptItem item = new ReceiptItem();
                    item.setName(cleanName);
                    item.setPrice(price);
                    item.setQuantity(BigDecimal.ONE);
                    item.setCategory(categorizer.categorize(cleanName));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private String parseLocation(String rawText) {
        Pattern pattern = Pattern.compile("(?i)([A-ZÆØÅæøå\\s]{3,30}\\s+(?:VEIEN|GATE|GATA|VEI|TORG|PLASS)\\s+\\d{1,4})");
        Matcher matcher = pattern.matcher(rawText);
        return matcher.find() ? matcher.group(1).replaceAll("\\s+", " ").trim() : null;
    }

    private LocalDate parseDate(String rawText) {
        Pattern pattern = Pattern.compile("(\\d{2,4})[.,\\-](\\d{2})[.,\\-](\\d{2,4})");
        Matcher matcher = pattern.matcher(rawText);
        while (matcher.find()) {
            try {
                int p1 = Integer.parseInt(matcher.group(1));
                int p2 = Integer.parseInt(matcher.group(2));
                int p3 = Integer.parseInt(matcher.group(3));

                int d, m, y;
                if (p1 > 1000) {
                    y = p1; m = p2; d = p3;
                } else {
                    d = p1; m = p2; y = p3 < 100 ? p3 + 2000 : p3;
                }

                if (m >= 1 && m <= 12 && d >= 1 && d <= 31) {
                    return LocalDate.of(y, m, d);
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private BigDecimal parseTotal(String rawText) {
        Pattern pattern = Pattern.compile("(?i)(?:BANK|AM JUNT|TOTAL|SUM)\\s*[:\\s]*(\\d{1,4}[.,\\s]\\s*\\d{2})");
        Matcher matcher = pattern.matcher(rawText);
        return matcher.find() ? parseAmount(matcher.group(1)) : null;
    }

    private String cleanName(String name) {
        return name.replaceAll("^[;,|\\!<>\\\\/\\-\\+]+\\s*", "")
                .replaceAll("(?i)\\b\\d{1,2}%\\b", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private BigDecimal parseAmount(String val) {
        try {
            return new BigDecimal(val.replaceAll("\\s+", "").replace(",", "."));
        } catch (Exception e) {
            return null;
        }
    }
}