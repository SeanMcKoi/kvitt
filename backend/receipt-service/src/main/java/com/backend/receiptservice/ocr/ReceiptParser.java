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

    // Trancher produktnavn -> finner 15 eller 25 (og tar høyde for feillest %-tegn som 2, 8, etc) -> finner krone og øre (med valgfrie mellomrom)
    private static final Pattern ITEM_PATTERN =
            Pattern.compile("(.+?)\\s+(?:15|25)\\s*[%28A-Za-z]?\\s*(\\d{1,4})\\s*[,\\.]\\s*(\\d{2})");

    private static final Pattern PRICE_PATTERN =
            Pattern.compile("(\\d{1,4})\\s*[,\\.]\\s*(\\d{2})");

    private static final Pattern VAT_PATTERN =
            Pattern.compile("(?i)\\b\\d{1,2}\\s*[%28]");

    private static final List<String> IGNORED_LINES = List.of(
            "Salgskvittering", "Salaskvittering", "ORG.NR", "Foretaksregisteret",
            "HILLERENVEIEN", "Kvitt", "OperNr", "Serienr", "TRUMF",
            "REGISTRERT", "MVA", "Grunnlag", "Trumf-grunnlag", "Mva Totalt"
    );

    public OcrResponse parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new OcrResponse(null, null, null, null, List.of(), rawText);
        }

        String[] merchantAndLocation = extractMerchantAndLocation(rawText);
        String merchant = merchantAndLocation[0];
        String location = merchantAndLocation[1];

        String date = extractDate(rawText);
        Double total = extractTotal(rawText);
        List<ReceiptItem> items = extractItems(rawText);

        return new OcrResponse(merchant, location, date, total, items, rawText);
    }

    private String[] extractMerchantAndLocation(String text) {
        List<String> knownMerchants = List.of(
                "KIWI", "REMA 1000", "REMA", "MENY", "SPAR", "COOP", "EXTRA", "OBS", "BUNNPRIS", "JOKER", "INNOM"
        );

        String[] lines = text.split("\\R");
        for (String rawLine : lines) {
            String line = cleanLine(rawLine);
            if (line.isBlank()) continue;

            String upper = line.toUpperCase();
            String foundMerchant = null;
            int targetIndex = -1;

            for (String merchant : knownMerchants) {
                int index = upper.indexOf(merchant);
                if (index >= 0) {
                    targetIndex = index;
                    foundMerchant = merchant;
                    break;
                }
            }

            if (targetIndex < 0) continue;

            line = line.substring(targetIndex);
            line = line.replaceAll("(?i)\\s+(aagaye|if|if\"|E|J|/|#|ny).*$", "");
            line = line.replaceAll("[^\\p{L}\\p{N}\\s&.-]", " ");
            line = line.replaceAll("\\s{2,}", " ");
            line = line.trim();

            String location = null;
            if (line.length() > foundMerchant.length()) {
                location = line.substring(foundMerchant.length()).trim();
                if (location.isBlank()) {
                    location = null;
                }
            }

            if ("REMA".equals(foundMerchant)) {
                foundMerchant = "REMA 1000";
            }

            return new String[]{foundMerchant, location};
        }

        return new String[]{"Ukjent Butikk", null};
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

        // Prioritet 1: Sum X varer YYY
        for (String rawLine : lines) {
            String line = cleanLine(rawLine);
            String lower = line.toLowerCase();
            if (lower.contains("sum") && (lower.contains("varer") || lower.contains("beløp"))) {
                Double price = extractLastPrice(line);
                if (price != null) return price;
            }
        }

        // Prioritet 2: BANK
        for (String rawLine : lines) {
            String line = cleanLine(rawLine);
            if (line.toUpperCase().contains("BANK")) {
                Double price = extractLastPrice(line);
                if (price != null) return price;
            }
        }

        // Prioritet 3: TOTAL / SUM
        for (String rawLine : lines) {
            String line = cleanLine(rawLine);
            if (line.toUpperCase().contains("TOTAL") || line.toUpperCase().contains("SUM")) {
                Double price = extractLastPrice(line);
                if (price != null) return price;
            }
        }

        return 0.0;
    }

    private List<ReceiptItem> extractItems(String text) {
        List<ReceiptItem> items = new ArrayList<>();
        String[] lines = text.split("\\R");

        for (String rawLine : lines) {
            String line = cleanLine(rawLine);
            if (line.isBlank() || isIgnoredLine(line)) {
                continue;
            }

            Matcher matcher = ITEM_PATTERN.matcher(line);
            if (!matcher.find()) {
                continue;
            }

            String productName = matcher.group(1).trim();
            BigDecimal price = parsePrice(matcher.group(2), matcher.group(3));

            productName = removeVat(productName);
            productName = cleanProductName(productName);

            productName = productName.replaceAll("^[\\p{L}\\p{N}]\\s+[-—–—]\\s+", "");
            productName = productName.replaceAll("^[^\\p{L}\\p{N}]+", "");

            if (productName.matches("^[A-ZæøåÆØÅ]\\s+.+")) {
                productName = productName.substring(2).trim();
            }

            if (productName.isBlank() || productName.length() < 2) {
                continue;
            }

            ReceiptItem item = new ReceiptItem();
            item.setName(productName);
            item.setQuantity(BigDecimal.ONE);
            item.setPrice(price);
            item.setCategory("GROCERIES");

            items.add(item);
        }

        return items;
    }

    private Double extractLastPrice(String line) {
        Matcher matcher = PRICE_PATTERN.matcher(line);
        Double lastPrice = null;
        while (matcher.find()) {
            BigDecimal price = parsePrice(matcher.group(1), matcher.group(2));
            if (price != null) {
                lastPrice = price.doubleValue();
            }
        }
        return lastPrice;
    }

    private String cleanLine(String line) {
        if (line == null) return "";
        return line.trim();
    }

    private boolean isIgnoredLine(String line) {
        String upper = line.toUpperCase();
        for (String ignored : IGNORED_LINES) {
            if (upper.contains(ignored.toUpperCase())) {
                return true;
            }
        }
        return false;
    }

    private BigDecimal parsePrice(String main, String cents) {
        try {
            String priceStr = main.replaceAll("\\s+", "") + "." + cents.replaceAll("\\s+", "");
            return new BigDecimal(priceStr);
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private String removeVat(String name) {
        return VAT_PATTERN.matcher(name).replaceAll("").trim();
    }

    private String cleanProductName(String name) {
        return name.replaceAll("[—_\\*•—–-]", " ").replaceAll("\\s{2,}", " ").trim();
    }
}
