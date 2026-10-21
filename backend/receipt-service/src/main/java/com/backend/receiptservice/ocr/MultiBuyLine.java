package com.backend.receiptservice.ocr;

import com.backend.receiptservice.receipt.ReceiptItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MultiBuyLine {

    private static final Pattern PATTERN = Pattern.compile(
            "(?i)^\\s*(\\d{1,3})\\s*[X×]\\s*(?:KR\\.?\\s*)?(\\d{1,4}\\s*[.,]\\s*\\d{2})\\s*$"
    );

    private MultiBuyLine() {
    }

    public static boolean applyToLastItem(String line, List<ReceiptItem> items) {
        if (line == null) {
            return false;
        }

        Matcher matcher = PATTERN.matcher(line);
        if (!matcher.matches()) {
            return false;
        }

        if (items.isEmpty()) {
            return true;
        }

        BigDecimal quantity = new BigDecimal(matcher.group(1));
        BigDecimal unitPrice = new BigDecimal(matcher.group(2).replaceAll("\\s+", "").replace(",", "."));
        ReceiptItem item = items.get(items.size() - 1);

        if (quantity.signum() <= 0 || item.getPrice() == null) {
            return true;
        }

        if (unitPrice.multiply(quantity).compareTo(item.getPrice()) == 0) {
            item.setQuantity(quantity);
            item.setPrice(unitPrice);
        }

        return true;
    }
}
