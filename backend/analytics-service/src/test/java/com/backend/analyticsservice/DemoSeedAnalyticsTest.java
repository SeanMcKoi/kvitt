package com.backend.analyticsservice;

import com.backend.analyticsservice.analysis.AnalyticsFilter;
import com.backend.analyticsservice.analysis.AnalyticsService;
import com.backend.analyticsservice.analysis.ItemSort;
import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.DailySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.PricePointDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.insights.InsightsService;
import com.backend.analyticsservice.snapshot.ReceiptSnapshotService;
import com.backend.analyticsservice.support.DemoReceiptSeed;
import com.backend.analyticsservice.support.ServiceTest;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static com.backend.analyticsservice.support.DemoReceiptSeed.DEMO_USER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ServiceTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DemoSeedAnalyticsTest {

    private static final String RECEIPT_ITEMS =
            "from receipt_items i join receipts r on r.id = i.receipt_id where r.user_id = ?";

    @Autowired
    private ReceiptSnapshotService snapshots;

    @Autowired
    private AnalyticsService analytics;

    @Autowired
    private InsightsService insights;

    @Autowired
    private JsonMapper json;

    private JdbcTemplate receipts;
    private List<ReceiptEvent> seededEvents;

    @BeforeAll
    void replaySeededEvents() {
        receipts = DemoReceiptSeed.receiptDatabase();

        seededEvents = receipts.queryForList(
                        "select payload from outbox_events where event_type = ? order by id",
                        String.class,
                        ReceiptEventTypes.CREATED
                )
                .stream()
                .map(payload -> json.readValue(payload, ReceiptEvent.class))
                .toList();

        seededEvents.forEach(snapshots::onReceiptCreated);
    }

    @Test
    void seedHasOneCreatedEventPerReceiptSpanningFourYears() {
        Integer receiptCount = receipts.queryForObject(
                "select count(*) from receipts where user_id = ?", Integer.class, DEMO_USER);

        List<MonthlySpendDto> months = analytics.getSpendingByMonth(DEMO_USER, AnalyticsFilter.none());

        assertThat(seededEvents).hasSize(receiptCount).allSatisfy(event -> {
            assertThat(event.getUserId()).isEqualTo(DEMO_USER);
            assertThat(event.getItems()).isNotEmpty();
            assertThat(itemSum(event).setScale(2, RoundingMode.HALF_UP)).isEqualByComparingTo(event.getTotalAmount());
        });
        assertThat(months.getFirst().month()).isEqualTo(YearMonth.now().minusMonths(47).toString());
        assertThat(months).hasSizeBetween(47, 48);
    }

    @Test
    void summaryMatchesTheReceiptDatabase() {
        var summary = analytics.getSummary(DEMO_USER, AnalyticsFilter.none());

        Map<String, Object> expected = receipts.queryForMap("""
                select count(*) as receipts,
                       sum(total_amount) as total,
                       (select count(*) %s) as items
                from receipts where user_id = ?
                """.formatted(RECEIPT_ITEMS), DEMO_USER, DEMO_USER);

        assertThat(summary.receiptCount()).isEqualTo(((Number) expected.get("receipts")).longValue());
        assertThat(summary.totalSpent()).isEqualByComparingTo((BigDecimal) expected.get("total"));
        assertThat(summary.itemCount()).isEqualTo(((Number) expected.get("items")).longValue());
    }

    @Test
    void monthlyTotalsMatchTheReceiptDatabase() {
        Map<String, String> expected = amounts("""
                select to_char(receipt_date, 'YYYY-MM'), sum(total_amount)
                from receipts where user_id = ?
                group by 1
                """, DEMO_USER);

        assertThat(byKey(analytics.getSpendingByMonth(DEMO_USER, AnalyticsFilter.none()),
                MonthlySpendDto::month, MonthlySpendDto::totalSpent))
                .isEqualTo(expected);
    }

    @Test
    void categoryTotalsMatchTheReceiptDatabase() {
        Map<String, String> expected = amounts("""
                select coalesce(i.category, 'Uncategorized'), sum(i.price * i.quantity)
                %s
                group by 1
                """.formatted(RECEIPT_ITEMS), DEMO_USER);

        List<CategorySpendDto> categories = analytics.getSpendingByCategory(DEMO_USER, AnalyticsFilter.none());

        assertThat(byKey(categories, CategorySpendDto::category, CategorySpendDto::totalSpent)).isEqualTo(expected);
        assertThat(categories).extracting(CategorySpendDto::totalSpent).isSortedAccordingTo((a, b) -> b.compareTo(a));
    }

    @Test
    void storeTotalsAndVisitsMatchTheReceiptDatabase() {
        Map<String, String> expected = amounts("""
                select store_name, sum(total_amount)
                from receipts where user_id = ?
                group by 1
                """, DEMO_USER);

        Map<String, String> expectedVisits = amounts("""
                select store_name, count(*)
                from receipts where user_id = ?
                group by 1
                """, DEMO_USER);

        List<StoreSpendDto> stores = analytics.getSpendingByStore(DEMO_USER, AnalyticsFilter.none());

        assertThat(byKey(stores, StoreSpendDto::storeName, StoreSpendDto::totalSpent)).isEqualTo(expected);
        assertThat(byKey(stores, StoreSpendDto::storeName, store -> BigDecimal.valueOf(store.receiptCount())))
                .isEqualTo(expectedVisits);
    }

    @Test
    void categoryAndDateFilterOnlyCountMatchingItems() {
        LocalDate from = YearMonth.now().minusMonths(12).atDay(1);
        LocalDate to = YearMonth.now().minusMonths(1).atEndOfMonth();
        var filter = new AnalyticsFilter(from, to, "DAIRY_AND_EGGS", null);

        Map<String, String> expected = amounts("""
                select to_char(r.receipt_date, 'YYYY-MM'), sum(i.price * i.quantity)
                %s and i.category = 'DAIRY_AND_EGGS' and r.receipt_date between ? and ?
                group by 1
                """.formatted(RECEIPT_ITEMS), DEMO_USER, from, to);

        Map<String, Object> expectedSummary = receipts.queryForMap("""
                select count(distinct r.id) as receipts, sum(i.price * i.quantity) as total, count(*) as items
                %s and i.category = 'DAIRY_AND_EGGS' and r.receipt_date between ? and ?
                """.formatted(RECEIPT_ITEMS), DEMO_USER, from, to);

        var summary = analytics.getSummary(DEMO_USER, filter);

        assertThat(byKey(analytics.getSpendingByMonth(DEMO_USER, filter),
                MonthlySpendDto::month, MonthlySpendDto::totalSpent))
                .hasSize(12)
                .isEqualTo(expected);
        assertThat(summary.receiptCount()).isEqualTo(((Number) expectedSummary.get("receipts")).longValue());
        assertThat(summary.totalSpent()).isEqualByComparingTo((BigDecimal) expectedSummary.get("total"));
        assertThat(summary.itemCount()).isEqualTo(((Number) expectedSummary.get("items")).longValue());
    }

    @Test
    void storeFilterOnlyShowsWhatThatStoreSells() {
        var vinmonopolet = new AnalyticsFilter(null, null, null, "Vinmonopolet");

        assertThat(analytics.getSpendingByCategory(DEMO_USER, vinmonopolet))
                .isNotEmpty()
                .extracting(CategorySpendDto::category)
                .isSubsetOf("ALCOHOL", "DEPOSIT");
        assertThat(analytics.getSpendingByStore(DEMO_USER, vinmonopolet))
                .extracting(StoreSpendDto::storeName)
                .containsExactly("Vinmonopolet");
    }

    @Test
    void dailySpendingAddsUpToTheTotal() {
        List<DailySpendDto> days = analytics.getSpendingByDay(DEMO_USER, AnalyticsFilter.none());

        Integer distinctDays = receipts.queryForObject(
                "select count(distinct receipt_date) from receipts where user_id = ?", Integer.class, DEMO_USER);

        assertThat(days).hasSize(distinctDays);
        assertThat(days).extracting(DailySpendDto::date).isSorted();
        assertThat(days.stream().map(DailySpendDto::totalSpent).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo(analytics.getSummary(DEMO_USER, AnalyticsFilter.none()).totalSpent());
    }

    @Test
    void mostBoughtItemsMatchTheReceiptDatabase() {
        List<String> expected = receipts.query("""
                        select lower(trim(i.name)) as name, count(distinct r.id) as purchases, sum(i.price * i.quantity) as spent
                        %s
                        group by 1
                        order by purchases desc, spent desc
                        limit 10
                        """.formatted(RECEIPT_ITEMS),
                (row, n) -> row.getString("name") + " " + row.getLong("purchases") + " " + plain(row.getBigDecimal("spent")),
                DEMO_USER);

        assertThat(analytics.getTopItems(DEMO_USER, AnalyticsFilter.none(), ItemSort.COUNT, 10))
                .extracting(item -> item.name().toLowerCase() + " " + item.purchaseCount() + " " + plain(item.totalSpent()))
                .containsExactlyElementsOf(expected);
    }

    @Test
    void biggestSpendItemsMatchTheReceiptDatabase() {
        List<String> expected = receipts.query("""
                        select lower(trim(i.name)) as name, sum(i.price * i.quantity) as spent
                        %s
                        group by 1
                        order by spent desc
                        limit 10
                        """.formatted(RECEIPT_ITEMS),
                (row, n) -> row.getString("name") + " " + plain(row.getBigDecimal("spent")),
                DEMO_USER);

        assertThat(analytics.getTopItems(DEMO_USER, AnalyticsFilter.none(), ItemSort.SPEND, 10))
                .extracting(item -> item.name().toLowerCase() + " " + plain(item.totalSpent()))
                .containsExactlyElementsOf(expected);
    }

    @Test
    void priceHistoryShowsTheSeededPriceIncrease() {
        List<PricePointDto> history = analytics.getPriceHistory(DEMO_USER, "  tine lettmelk 1l ");

        Integer purchases = receipts.queryForObject(
                "select count(*) " + RECEIPT_ITEMS + " and i.name = 'TINE LETTMELK 1L'", Integer.class, DEMO_USER);

        LocalDate oneYearIn = YearMonth.now().minusMonths(35).atDay(1);
        LocalDate lastYear = YearMonth.now().minusMonths(11).atDay(1);

        assertThat(history).hasSize(purchases);
        assertThat(history).extracting(PricePointDto::date).isSorted();
        assertThat(averagePrice(history, point -> point.date().isAfter(lastYear)))
                .isGreaterThan(averagePrice(history, point -> point.date().isBefore(oneYearIn)));
    }

    @Test
    void insightsForLastMonthAreCapped() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        var period = new AnalyticsFilter(lastMonth.atDay(1), lastMonth.atEndOfMonth(), null, null);

        assertThat(insights.getInsights(DEMO_USER, period))
                .hasSizeLessThanOrEqualTo(5)
                .allSatisfy(insight -> assertThat(insight.title()).isNotBlank());
    }

    @Test
    void periodWithoutReceiptsHasNoInsights() {
        var before = new AnalyticsFilter(LocalDate.of(2000, 1, 1), LocalDate.of(2000, 1, 31), null, null);

        assertThat(insights.getInsights(DEMO_USER, before)).isEmpty();
        assertThat(analytics.getSummary(DEMO_USER, before).totalSpent()).isEqualByComparingTo("0");
    }

    @Test
    void replayingTheSeedChangesNothing() {
        var before = analytics.getSummary(DEMO_USER, AnalyticsFilter.none());

        seededEvents.forEach(snapshots::onReceiptCreated);

        assertThat(analytics.getSummary(DEMO_USER, AnalyticsFilter.none())).isEqualTo(before);
    }

    @Test
    void updatesApplyInOrderAndDeletesRemoveTheReceipt() {
        long user = 99L;
        long receiptId = 10_000_000L;
        LocalDateTime t0 = LocalDateTime.of(2026, 3, 1, 12, 0);

        snapshots.onReceiptCreated(event("e1", ReceiptEventTypes.CREATED, user, receiptId, t0, "100.00"));
        snapshots.onReceiptUpdated(event("e2", ReceiptEventTypes.UPDATED, user, receiptId, t0.plusMinutes(5), "150.00"));
        snapshots.onReceiptUpdated(event("e0", ReceiptEventTypes.UPDATED, user, receiptId, t0.minusMinutes(5), "50.00"));

        var summary = analytics.getSummary(user, AnalyticsFilter.none());
        assertThat(summary.receiptCount()).isOne();
        assertThat(summary.totalSpent()).isEqualByComparingTo("150.00");

        snapshots.onReceiptDeleted(event("e3", ReceiptEventTypes.DELETED, user, receiptId, t0.plusMinutes(10), null));

        assertThat(analytics.getSummary(user, AnalyticsFilter.none()).receiptCount()).isZero();
        assertThat(analytics.getSummary(DEMO_USER, AnalyticsFilter.none()).receiptCount()).isEqualTo(seededEvents.size());
    }

    @Test
    void invalidRequestsAreRejected() {
        assertThatThrownBy(() -> analytics.getTopItems(DEMO_USER, AnalyticsFilter.none(), ItemSort.COUNT, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> analytics.getPriceHistory(DEMO_USER, " "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> insights.getInsights(DEMO_USER,
                new AnalyticsFilter(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static ReceiptEvent event(String id, String type, long user, long receiptId, LocalDateTime at, String total) {
        return ReceiptEvent.builder()
                .eventId(id)
                .eventType(type)
                .occurredAt(at)
                .userId(user)
                .receiptId(receiptId)
                .storeName("KIWI")
                .receiptDate(at.toLocalDate())
                .totalAmount(total == null ? null : new BigDecimal(total))
                .items(total == null ? List.of() : List.of(
                        new ReceiptEvent.EventItem("MELK", BigDecimal.ONE, new BigDecimal(total), "DAIRY_AND_EGGS")))
                .build();
    }

    private static BigDecimal itemSum(ReceiptEvent event) {
        return event.getItems().stream()
                .map(item -> item.getPrice().multiply(item.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal averagePrice(List<PricePointDto> history, Predicate<PricePointDto> period) {
        List<BigDecimal> prices = history.stream().filter(period).map(PricePointDto::unitPrice).toList();

        assertThat(prices).isNotEmpty();

        return prices.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(prices.size()), 2, RoundingMode.HALF_UP);
    }

    private Map<String, String> amounts(String sql, Object... args) {
        return receipts.query(sql, (row, n) -> Map.entry(row.getString(1), plain(row.getBigDecimal(2))), args)
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, TreeMap::new));
    }

    private static <T> Map<String, String> byKey(List<T> rows, Function<T, String> key, Function<T, BigDecimal> amount) {
        return rows.stream().collect(Collectors.toMap(key, row -> plain(amount.apply(row)), (a, b) -> a, TreeMap::new));
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
