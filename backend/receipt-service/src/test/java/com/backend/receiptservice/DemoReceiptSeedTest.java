package com.backend.receiptservice;

import com.backend.kvitt.events.KvittTopics;
import com.backend.kvitt.events.ReceiptEventTypes;
import com.backend.receiptservice.ocr.ItemCategory;
import com.backend.receiptservice.receipt.ReceiptService;
import com.backend.receiptservice.support.ServiceTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ServiceTest
class DemoReceiptSeedTest {

    private static final long DEMO_USER = 1L;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ReceiptService receiptService;

    @Test
    void demoUserHasFourYearsOfReceiptsAndNothingInTheFuture() {
        LocalDate first = jdbc.queryForObject("select min(receipt_date) from receipts where user_id = ?", LocalDate.class, DEMO_USER);
        LocalDate last = jdbc.queryForObject("select max(receipt_date) from receipts where user_id = ?", LocalDate.class, DEMO_USER);
        Integer months = jdbc.queryForObject(
                "select count(distinct date_trunc('month', receipt_date)) from receipts where user_id = ?", Integer.class, DEMO_USER);

        assertThat(YearMonth.from(first)).isEqualTo(YearMonth.now().minusMonths(47));
        assertThat(last).isBeforeOrEqualTo(LocalDate.now());
        assertThat(months).isBetween(47, 48);
    }

    @Test
    void everyReceiptTotalIsItsItemsRounded() {
        Integer mismatches = jdbc.queryForObject("""
                select count(*) from receipts r
                where r.total_amount <> (select round(sum(i.price * i.quantity), 2) from receipt_items i where i.receipt_id = r.id)
                """, Integer.class);
        Integer empty = jdbc.queryForObject(
                "select count(*) from receipts r where not exists (select 1 from receipt_items i where i.receipt_id = r.id)",
                Integer.class);

        assertThat(mismatches).isZero();
        assertThat(empty).isZero();
    }

    @Test
    void everyReceiptHasOneUnpublishedCreatedEvent() {
        Integer receipts = jdbc.queryForObject("select count(*) from receipts", Integer.class);
        Integer events = jdbc.queryForObject("""
                select count(distinct message_key) from outbox_events
                where topic = ? and event_type = ? and published_at is null
                """, Integer.class, KvittTopics.RECEIPT_EVENTS, ReceiptEventTypes.CREATED);
        Integer orphans = jdbc.queryForObject("""
                select count(*) from outbox_events e
                where not exists (select 1 from receipts r where r.id::text = e.message_key)
                """, Integer.class);

        assertThat(events).isEqualTo(receipts);
        assertThat(orphans).isZero();
    }

    @Test
    void seededCategoriesAreKnownAndDepositsArePant() {
        List<String> categories = jdbc.queryForList("select distinct category from receipt_items", String.class);
        List<String> depositNames = jdbc.queryForList(
                "select distinct name from receipt_items where category = 'DEPOSIT'", String.class);

        assertThat(categories).isSubsetOf(Arrays.stream(ItemCategory.values()).map(Enum::name).toList());
        assertThat(depositNames).containsExactly("PANT");
    }

    @Test
    void receiptServiceOnlyReturnsTheDemoReceiptsToTheDemoUser() {
        Integer receipts = jdbc.queryForObject("select count(*) from receipts where user_id = ?", Integer.class, DEMO_USER);

        assertThat(receiptService.getReceiptsByUserId(DEMO_USER)).hasSize(receipts);
        assertThat(receiptService.getReceiptsByUserId(2L)).isEmpty();
    }
}
