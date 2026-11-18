package com.backend.budgetservice;

import com.backend.budgetservice.budget.BudgetHistory;
import com.backend.budgetservice.budget.BudgetService;
import com.backend.budgetservice.budget.MerchantCategoryService;
import com.backend.budgetservice.budget.SubBudget;
import com.backend.budgetservice.budget.SubBudgetRepository;
import com.backend.budgetservice.budget.SubBudgetService;
import com.backend.budgetservice.events.ReceiptEventConsumer;
import com.backend.budgetservice.receipt.MerchantBudgetMappingService;
import com.backend.budgetservice.receipt.Receipt;
import com.backend.budgetservice.receipt.ReceiptRepository;
import com.backend.budgetservice.support.DemoReceiptSeed;
import com.backend.budgetservice.support.ServiceTest;
import com.backend.kvitt.events.ReceiptEvent;
import com.backend.kvitt.events.ReceiptEventTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static com.backend.budgetservice.support.DemoReceiptSeed.DEMO_USER;
import static org.assertj.core.api.Assertions.assertThat;

@ServiceTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DemoSeedBudgetTest {

    private static final BigDecimal MONTHLY_BUDGET = new BigDecimal("10000.00");

    @Autowired
    private ReceiptRepository receipts;

    @Autowired
    private MerchantCategoryService merchantCategories;

    @Autowired
    private MerchantBudgetMappingService merchantMappings;

    @Autowired
    private SubBudgetRepository subBudgetRepository;

    @Autowired
    private SubBudgetService subBudgets;

    @Autowired
    private BudgetService budgets;

    @Autowired
    private JsonMapper json;

    private JdbcTemplate receiptDatabase;
    private List<ReceiptEvent> seededEvents;
    private SubBudget groceries;
    private SubBudget alcohol;

    @BeforeAll
    void replaySeededEvents() {
        receiptDatabase = DemoReceiptSeed.receiptDatabase();

        budgets.createOrUpdateBudget(DEMO_USER, MONTHLY_BUDGET);
        groceries = subBudgets.createSubBudget(DEMO_USER, "Dagligvarer", new BigDecimal("6000"));
        alcohol = subBudgets.createSubBudget(DEMO_USER, "Alcohol", new BigDecimal("1000"));

        seededEvents = receiptDatabase.queryForList(
                        "select payload from outbox_events where event_type = ? order by id",
                        String.class,
                        ReceiptEventTypes.CREATED
                )
                .stream()
                .map(payload -> json.readValue(payload, ReceiptEvent.class))
                .toList();

        ReceiptEventConsumer consumer =
                new ReceiptEventConsumer(receipts, merchantCategories, merchantMappings, subBudgetRepository);

        seededEvents.forEach(consumer::consume);
    }

    @Test
    void everySeededReceiptIsStoredWithItsStoreCategoryAndSubBudget() {
        List<Receipt> stored = receipts.findByUserId(DEMO_USER);

        assertThat(stored).hasSize(seededEvents.size()).allSatisfy(receipt -> {
            boolean wine = "Vinmonopolet".equals(receipt.getStoreName());

            assertThat(receipt.getCategory()).isEqualTo(wine ? "ALCOHOL" : "GROCERIES");
            assertThat(receipt.getSubBudgetId()).isEqualTo(wine ? alcohol.getId() : groceries.getId());
        });
    }

    @Test
    void thisMonthsSpendingMatchesTheReceiptDatabase() {
        YearMonth month = YearMonth.now();

        assertThat(budgets.getSpentThisMonth(DEMO_USER)).isEqualByComparingTo(spent(month, null));

        Map<Long, BigDecimal> bySubBudget = budgets.getSubBudgetSpendingThisMonth(DEMO_USER);

        assertThat(bySubBudget.getOrDefault(groceries.getId(), BigDecimal.ZERO))
                .isEqualByComparingTo(spent(month, false));
        assertThat(bySubBudget.getOrDefault(alcohol.getId(), BigDecimal.ZERO))
                .isEqualByComparingTo(spent(month, true));

        var summary = budgets.getBudgetSummary(DEMO_USER).orElseThrow();
        assertThat(summary.getRemaining()).isEqualByComparingTo(MONTHLY_BUDGET.subtract(spent(month, null)));
    }

    @Test
    void historySnapshotForEachOfTheLastTwelveMonthsMatchesTheReceiptDatabase() {
        for (int monthsAgo = 1; monthsAgo <= 12; monthsAgo++) {
            YearMonth month = YearMonth.now().minusMonths(monthsAgo);

            BudgetHistory history = budgets.createHistorySnapshot(DEMO_USER, month);

            assertThat(history.getSpent()).as(month.toString()).isEqualByComparingTo(spent(month, null));
            assertThat(history.getSpent()).as(month.toString()).isPositive();
            assertThat(history.getRemaining()).isEqualByComparingTo(MONTHLY_BUDGET.subtract(history.getSpent()));
        }

        assertThat(budgets.getBudgetHistory(DEMO_USER)).hasSize(12);
    }

    private BigDecimal spent(YearMonth month, Boolean wine) {
        String store = wine == null ? "" : wine ? " and store_name = 'Vinmonopolet'" : " and store_name <> 'Vinmonopolet'";

        return receiptDatabase.queryForObject(
                "select coalesce(sum(total_amount), 0) from receipts where user_id = ? and receipt_date between ? and ?" + store,
                BigDecimal.class,
                DEMO_USER, month.atDay(1), month.atEndOfMonth()
        );
    }
}
