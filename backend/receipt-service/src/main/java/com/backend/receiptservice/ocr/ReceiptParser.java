package com.backend.receiptservice.ocr;

import com.backend.receiptservice.receipt.ReceiptItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ReceiptParser {

    private static final Pattern DATE_PATTERN =
            Pattern.compile("\\b(\\d{2}\\.\\d{2}\\.\\d{2,4})\\s+\\d{2}:\\d{2}\\b");

    private static final Pattern ITEM_PATTERN =
            Pattern.compile("^(.+?)\\s+\\d{1,2}\\s*%\\s*(\\d{1,4})\\s*[,\\.]\\s*(\\d{2}).*$");

    private static final Pattern PRICE_PATTERN =
            Pattern.compile("(\\d{1,4})\\s*[,\\.]\\s*(\\d{2})");

    public OcrResponse parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new OcrResponse(null, null, null, List.of(), rawText);
        }

        String merchant = extractMerchant(rawText);
        String date = extractDate(rawText);
        Double total = extractTotal(rawText);
        List<ReceiptItem> items = extractItems(rawText);

        return new OcrResponse(merchant, date, total, items, rawText);
    }

    private String extractMerchant(String text) {
        String[] lines = text.split("\\R");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isBlank()) continue;

            String upper = line.toUpperCase();
            int kiwiIndex = upper.indexOf("KIWI");
            int remaIndex = upper.indexOf("REMA");

            int targetIndex = kiwiIndex >= 0 ? kiwiIndex : remaIndex;
            if (targetIndex < 0) continue;

            line = line.substring(targetIndex);
            line = line.replaceAll("(?i)\\s+(aagaye|if|if\"|E|J|/).*$", "");
            line = line.replaceAll("[^\\p{L}\\p{N}\\s&.-]", " ");
            line = line.replaceAll("\\s{2,}", " ");
            return line.trim();
        }
        return null;
    }

    private String extractDate(String text) {
        Matcher matcher = DATE_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private Double extractTotal(String text) {
        String[] lines = text.split("\\R");
        // Leter etter linjer som inneholder "TOTAL", "SUM" eller "BANK"
        for (String rawLine : lines) {
            String line = rawLine.toUpperCase();
            if (line.contains("TOTAL") || line.contains("SUM") || line.contains("TOTALBELØP")) {
                Matcher matcher = PRICE_PATTERN.matcher(line);
                if (matcher.find()) {
                    try {
                        String priceStr = matcher.group(1) + "." + matcher.group(2);
                        return Double.parseDouble(priceStr);
                    } catch (NumberFormatException e) {
                        // Ignorer og prøv neste linje
                    }
                }
            }
        }
        return 0.0;
    }

    private List<ReceiptItem> extractItems(String text) {
        List<ReceiptItem> items = new ArrayList<>();
        String[] lines = text.split("\\R");

        for (String line : lines) {
            Matcher matcher = ITEM_PATTERN.matcher(line.trim());
            if (matcher.find()) {
                String name = matcher.group(1).trim();

                // Parser pris fra regex-gruppene (f.eks "54" og "90" blir 54.90)
                String priceStr = matcher.group(2) + "." + matcher.group(3);
                BigDecimal price = new BigDecimal(priceStr);

                ReceiptItem item = new ReceiptItem();
                item.setName(name);
                item.setQuantity(BigDecimal.ONE); // Standard fallback
                item.setPrice(price);
                item.setCategory("GROCERIES"); // Midlertidig standardkategori før BudgetService tar over

                items.add(item);
            }
        }
        return items;
    }
}
