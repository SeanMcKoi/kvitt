package com.backend.analyticsservice.insights;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.ReceiptTotalDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.analysis.dto.TopItemDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class InsightRules {

    static final int MAX_INSIGHTS = 5;

    static final double CATEGORY_MIN_CHANGE = 0.25;
    static final BigDecimal CATEGORY_MIN_DIFFERENCE = new BigDecimal("200");
    static final double PRICE_MIN_INCREASE = 0.10;
    static final double UNCATEGORIZED_MIN_SHARE = 0.10;

    static final int MAX_PRICE_INSIGHTS = 2;
    static final int MAX_NEW_STORE_INSIGHTS = 2;

    private static final double INFORMATIONAL_WEIGHT = 0.5;

    private static final String UNCATEGORIZED = "Uncategorized";

    private static final Locale NORWEGIAN = Locale.forLanguageTag("nb-NO");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK);

    record Scored(InsightDto insight, double score) {
    }

    private InsightRules() {
    }

    public static List<InsightDto> evaluate(InsightInputs inputs) {

        if (inputs.periodTotal() == null || inputs.periodTotal().signum() <= 0) {
            return List.of();
        }

        List<Scored> candidates = new ArrayList<>();

        candidates.addAll(categoryChanges(inputs));
        candidates.addAll(priceIncreases(inputs));
        candidates.addAll(newStores(inputs));
        candidates.addAll(uncategorizedShare(inputs));
        candidates.addAll(largestReceipt(inputs));

        return candidates.stream()
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(MAX_INSIGHTS)
                .map(Scored::insight)
                .toList();
    }

    static List<Scored> categoryChanges(InsightInputs inputs) {

        if (inputs.baselineCategories() == null || inputs.baselinePeriods() <= 0) {
            return List.of();
        }

        Map<String, BigDecimal> baseline = new HashMap<>();

        for (CategorySpendDto category : inputs.baselineCategories()) {
            baseline.put(category.category(), category.totalSpent());
        }

        BigDecimal periods = BigDecimal.valueOf(inputs.baselinePeriods());
        List<Scored> result = new ArrayList<>();

        for (CategorySpendDto category : inputs.categories()) {

            BigDecimal baselineTotal = baseline.get(category.category());

            if (UNCATEGORIZED.equals(category.category()) || baselineTotal == null || baselineTotal.signum() <= 0) {
                continue;
            }

            BigDecimal average = baselineTotal.divide(periods, 2, RoundingMode.HALF_UP);
            BigDecimal difference = category.totalSpent().subtract(average);
            double change = difference.doubleValue() / average.doubleValue();

            if (Math.abs(change) < CATEGORY_MIN_CHANGE || difference.abs().compareTo(CATEGORY_MIN_DIFFERENCE) < 0) {
                continue;
            }

            boolean isUp = difference.signum() > 0;

            result.add(new Scored(
                    new InsightDto(
                            "category-change",
                            isUp ? "negative" : "positive",
                            "%s %s %s".formatted(categoryLabel(category.category()), isUp ? "up" : "down", percent(change)),
                            "%s this period, vs %s on average in the %d periods before."
                                    .formatted(kroner(category.totalSpent()), kroner(average), inputs.baselinePeriods()),
                            InsightLink.category(category.category())
                    ),
                    share(difference.abs(), inputs.periodTotal())
            ));
        }

        return result;
    }

    static List<Scored> priceIncreases(InsightInputs inputs) {

        List<Scored> result = new ArrayList<>();

        for (TopItemDto item : inputs.items()) {

            if (item.purchaseCount() < 2
                    || item.averageUnitPrice() == null
                    || item.averageUnitPrice().signum() <= 0
                    || item.lastUnitPrice() == null) {
                continue;
            }

            BigDecimal increase = item.lastUnitPrice().subtract(item.averageUnitPrice());
            double change = increase.doubleValue() / item.averageUnitPrice().doubleValue();

            if (change < PRICE_MIN_INCREASE) {
                continue;
            }

            BigDecimal extra = increase.multiply(item.totalQuantity() != null ? item.totalQuantity() : BigDecimal.ONE);

            result.add(new Scored(
                    new InsightDto(
                            "price-increase",
                            "negative",
                            "%s costs %s more".formatted(item.name(), percent(change)),
                            "Last paid %s, vs %s on average this period."
                                    .formatted(kroner2(item.lastUnitPrice()), kroner2(item.averageUnitPrice())),
                            InsightLink.item(item.name())
                    ),
                    share(extra, inputs.periodTotal())
            ));
        }

        return topByScore(result, MAX_PRICE_INSIGHTS);
    }

    static List<Scored> newStores(InsightInputs inputs) {

        if (inputs.storesBefore() == null) {
            return List.of();
        }

        List<Scored> result = new ArrayList<>();

        for (StoreSpendDto store : inputs.stores()) {

            if (store.storeName() == null || inputs.storesBefore().contains(store.storeName())) {
                continue;
            }

            result.add(new Scored(
                    new InsightDto(
                            "new-store",
                            "neutral",
                            "New store: %s".formatted(store.storeName()),
                            "First time here. %s across %d %s this period."
                                    .formatted(
                                            kroner(store.totalSpent()),
                                            store.receiptCount(),
                                            store.receiptCount() == 1 ? "receipt" : "receipts"
                                    ),
                            InsightLink.store(store.storeName())
                    ),
                    share(store.totalSpent(), inputs.periodTotal()) * INFORMATIONAL_WEIGHT
            ));
        }

        return topByScore(result, MAX_NEW_STORE_INSIGHTS);
    }

    static List<Scored> uncategorizedShare(InsightInputs inputs) {

        BigDecimal itemTotal = inputs.categories().stream()
                .map(CategorySpendDto::totalSpent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal uncategorized = inputs.categories().stream()
                .filter(category -> UNCATEGORIZED.equals(category.category()))
                .map(CategorySpendDto::totalSpent)
                .findFirst()
                .orElse(BigDecimal.ZERO);

        if (itemTotal.signum() <= 0) {
            return List.of();
        }

        double share = uncategorized.doubleValue() / itemTotal.doubleValue();

        if (share < UNCATEGORIZED_MIN_SHARE) {
            return List.of();
        }

        return List.of(new Scored(
                new InsightDto(
                        "uncategorized",
                        "neutral",
                        "%s of spending has no category".formatted(percent(share)),
                        "Categorizing items on your receipts makes these insights sharper.",
                        InsightLink.category(UNCATEGORIZED)
                ),
                share * INFORMATIONAL_WEIGHT
        ));
    }

    static List<Scored> largestReceipt(InsightInputs inputs) {

        ReceiptTotalDto receipt = inputs.largestReceipt();

        if (receipt == null || inputs.receiptCount() < 2 || receipt.totalAmount() == null) {
            return List.of();
        }

        BigDecimal average = inputs.periodTotal()
                .divide(BigDecimal.valueOf(inputs.receiptCount()), 2, RoundingMode.HALF_UP);

        double timesAverage = receipt.totalAmount().doubleValue() / average.doubleValue();
        String store = receipt.storeName() != null ? receipt.storeName() : "Unknown store";
        String day = receipt.date() != null ? " on " + DAY.format(receipt.date()) : "";

        return List.of(new Scored(
                new InsightDto(
                        "largest-receipt",
                        "neutral",
                        "Biggest receipt: %s".formatted(kroner(receipt.totalAmount())),
                        "%s%s, %s your average receipt."
                                .formatted(store, day, String.format(NORWEGIAN, "%.1f×", timesAverage)),
                        receipt.date() != null
                                ? InsightLink.storeOnDay(receipt.storeName(), receipt.date())
                                : InsightLink.store(receipt.storeName())
                ),
                share(receipt.totalAmount().subtract(average).max(BigDecimal.ZERO), inputs.periodTotal())
                        * INFORMATIONAL_WEIGHT
        ));
    }

    private static List<Scored> topByScore(List<Scored> scored, int limit) {
        return scored.stream()
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(limit)
                .toList();
    }

    private static double share(BigDecimal amount, BigDecimal total) {
        return amount.doubleValue() / total.doubleValue();
    }

    static String kroner(BigDecimal amount) {

        NumberFormat format = NumberFormat.getNumberInstance(NORWEGIAN);
        format.setMaximumFractionDigits(0);

        return format.format(amount) + " kr";
    }

    static String kroner2(BigDecimal amount) {

        NumberFormat format = NumberFormat.getNumberInstance(NORWEGIAN);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);

        return format.format(amount) + " kr";
    }

    static String categoryLabel(String category) {

        StringBuilder label = new StringBuilder();

        for (String word : category.toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) {
                continue;
            }

            if (!label.isEmpty()) {
                label.append(' ');
            }

            if (word.equals("and")) {
                label.append(word);
            } else {
                label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }

        return label.toString();
    }

    static String percent(double fraction) {
        return Math.round(Math.abs(fraction) * 100) + " %";
    }
}
