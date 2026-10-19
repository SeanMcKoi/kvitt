package com.backend.analyticsservice.insights;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.ReceiptTotalDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.analysis.dto.TopItemDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InsightRulesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 7);

    @Test
    void categoryWellAboveItsAverageIsFlaggedAsNegative() {

        var inputs = inputs()
                .categories(category("Snacks", "1000"))
                .baseline(category("Snacks", "1800"))
                .build();

        var insights = InsightRules.evaluate(inputs);

        assertThat(insights).singleElement().satisfies(insight -> {
            assertThat(insight.type()).isEqualTo("category-change");
            assertThat(insight.tone()).isEqualTo("negative");
            assertThat(insight.title()).isEqualTo("Snacks up 67 %");
            assertThat(insight.link().category()).isEqualTo("Snacks");
        });
    }

    @Test
    void categoryDropIsPositive() {

        var inputs = inputs()
                .categories(category("Takeaway", "300"))
                .baseline(category("Takeaway", "2700"))
                .build();

        assertThat(InsightRules.evaluate(inputs))
                .singleElement()
                .satisfies(insight -> {
                    assertThat(insight.tone()).isEqualTo("positive");
                    assertThat(insight.title()).isEqualTo("Takeaway down 67 %");
                });
    }

    @Test
    void smallChangesInKronerAreIgnoredEvenWhenThePercentIsBig() {

        var inputs = inputs()
                .categories(category("Candles", "120"))
                .baseline(category("Candles", "150"))
                .build();

        assertThat(InsightRules.categoryChanges(inputs)).isEmpty();
    }

    @Test
    void noBaselineMeansNoCategoryInsights() {

        var inputs = inputs()
                .categories(category("Snacks", "1000"))
                .build();

        assertThat(InsightRules.categoryChanges(inputs)).isEmpty();
    }

    @Test
    void priceIncreaseNeedsRepeatPurchasesAndTenPercent() {

        var inputs = inputs()
                .items(
                        item("Melk", 3, "3", "21.90", "24.60"),
                        item("Brød", 4, "4", "40.00", "42.00"),
                        item("Ost", 1, "1", "99.00", "120.00")
                )
                .build();

        assertThat(InsightRules.priceIncreases(inputs))
                .extracting(scored -> scored.insight().title())
                .containsExactly("Melk costs 12 % more");
    }

    @Test
    void newStoresOnlyWhenThereIsEarlierHistory() {

        var withHistory = inputs()
                .stores(store("KIWI", "300"), store("REMA 1000", "500"))
                .storesBefore(Set.of("REMA 1000"))
                .build();

        assertThat(InsightRules.newStores(withHistory))
                .extracting(scored -> scored.insight().title())
                .containsExactly("New store: KIWI");

        var withoutHistory = inputs()
                .stores(store("KIWI", "300"))
                .build();

        assertThat(InsightRules.newStores(withoutHistory)).isEmpty();
    }

    @Test
    void uncategorizedShareAboveTenPercentIsFlagged() {

        var inputs = inputs()
                .categories(category("Uncategorized", "300"), category("Groceries", "700"))
                .build();

        assertThat(InsightRules.uncategorizedShare(inputs))
                .singleElement()
                .satisfies(scored -> assertThat(scored.insight().title()).isEqualTo("30 % of spending has no category"));
    }

    @Test
    void largestReceiptLinksToThatDayAndStore() {

        var inputs = inputs()
                .receiptCount(4)
                .largestReceipt(new ReceiptTotalDto("JYSK", DAY, new BigDecimal("800")))
                .build();

        assertThat(InsightRules.largestReceipt(inputs))
                .singleElement()
                .satisfies(scored -> {
                    assertThat(scored.insight().link().store()).isEqualTo("JYSK");
                    assertThat(scored.insight().link().from()).isEqualTo(DAY);
                    assertThat(scored.insight().detail()).contains("3,2×");
                });
    }

    @Test
    void singleReceiptHasNoBiggestReceiptInsight() {

        var inputs = inputs()
                .receiptCount(1)
                .largestReceipt(new ReceiptTotalDto("JYSK", DAY, new BigDecimal("1000")))
                .build();

        assertThat(InsightRules.largestReceipt(inputs)).isEmpty();
    }

    @Test
    void resultIsCappedAndRankedByImpact() {

        var inputs = inputs()
                .categories(
                        category("A", "2000"), category("B", "1500"), category("C", "1200"),
                        category("D", "1100"), category("E", "1050"), category("F", "1000")
                )
                .baseline(
                        category("A", "1500"), category("B", "1500"), category("C", "1500"),
                        category("D", "1500"), category("E", "1500"), category("F", "1500")
                )
                .build();

        var insights = InsightRules.evaluate(inputs);

        assertThat(insights).hasSize(InsightRules.MAX_INSIGHTS);
        assertThat(insights.getFirst().title()).startsWith("A up");
    }

    @Test
    void nothingSpentMeansNoInsights() {

        assertThat(InsightRules.evaluate(inputs().total("0").build())).isEmpty();
    }

    private static CategorySpendDto category(String name, String total) {
        return new CategorySpendDto(name, new BigDecimal(total), 1L);
    }

    private static StoreSpendDto store(String name, String total) {
        return new StoreSpendDto(name, new BigDecimal(total), 1L, DAY);
    }

    private static TopItemDto item(String name, long purchases, String quantity, String average, String last) {
        return new TopItemDto(
                name,
                new BigDecimal(average).multiply(new BigDecimal(quantity)),
                purchases,
                new BigDecimal(quantity),
                new BigDecimal(average),
                new BigDecimal(last),
                DAY
        );
    }

    private static Builder inputs() {
        return new Builder();
    }

    private static final class Builder {

        private BigDecimal total = new BigDecimal("1000");
        private long receiptCount = 4;
        private List<CategorySpendDto> categories = List.of();
        private List<CategorySpendDto> baseline = null;
        private List<StoreSpendDto> stores = List.of();
        private Set<String> storesBefore = null;
        private ReceiptTotalDto largestReceipt = null;
        private List<TopItemDto> items = List.of();

        Builder total(String value) { total = new BigDecimal(value); return this; }
        Builder receiptCount(long value) { receiptCount = value; return this; }
        Builder categories(CategorySpendDto... values) { categories = List.of(values); return this; }
        Builder baseline(CategorySpendDto... values) { baseline = List.of(values); return this; }
        Builder stores(StoreSpendDto... values) { stores = List.of(values); return this; }
        Builder storesBefore(Set<String> values) { storesBefore = values; return this; }
        Builder largestReceipt(ReceiptTotalDto value) { largestReceipt = value; return this; }
        Builder items(TopItemDto... values) { items = List.of(values); return this; }

        InsightInputs build() {
            return new InsightInputs(
                    total, receiptCount, categories, baseline, 3,
                    stores, storesBefore, largestReceipt, items
            );
        }
    }
}
