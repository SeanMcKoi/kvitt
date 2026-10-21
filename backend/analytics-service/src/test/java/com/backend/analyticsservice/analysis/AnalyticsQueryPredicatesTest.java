package com.backend.analyticsservice.analysis;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnalyticsQueryPredicatesTest {

    private static final LocalDate FROM = LocalDate.of(2026, 1, 1);
    private static final LocalDate TO = LocalDate.of(2026, 3, 31);

    @Test
    void noFilterOnlyRestrictsUser() {

        var where = AnalyticsQueryRepository.Predicates.of(7L, AnalyticsFilter.none());

        assertThat(where.clause()).isEqualTo("where r.userId = :userId");
        assertThat(where.params()).containsOnlyKeys("userId").containsEntry("userId", 7L);
    }

    @Test
    void allFiltersAddTheirConditionsAndParams() {

        var filter = new AnalyticsFilter(FROM, TO, "Snacks", "Rema 1000");

        var where = AnalyticsQueryRepository.Predicates.of(7L, filter);

        assertThat(where.clause())
                .contains("r.receiptDate >= :from")
                .contains("r.receiptDate <= :to")
                .contains("r.storeName = :store")
                .contains("coalesce(i.category, 'Uncategorized') = :category");

        assertThat(where.params())
                .containsEntry("from", FROM)
                .containsEntry("to", TO)
                .containsEntry("store", "Rema 1000")
                .containsEntry("category", "Snacks");
    }

    @Test
    void openEndedRangeOnlyAddsOneBound() {

        var where = AnalyticsQueryRepository.Predicates.of(7L, new AnalyticsFilter(FROM, null, null, null));

        assertThat(where.clause()).contains(":from").doesNotContain(":to");
        assertThat(where.params()).containsOnlyKeys("userId", "from");
    }

    @Test
    void andAppendsConditionAndKeepsParams() {

        var where = AnalyticsQueryRepository.Predicates.of(7L, AnalyticsFilter.none())
                .and("r.receiptDate is not null");

        assertThat(where.clause()).endsWith(" and r.receiptDate is not null");
        assertThat(where.params()).containsOnlyKeys("userId");
    }

    @Test
    void blankTextFiltersAreIgnored() {

        var filter = new AnalyticsFilter(null, null, "  ", "");

        assertThat(filter.hasCategory()).isFalse();
        assertThat(filter.store()).isNull();
    }

    @Test
    void reversedRangeIsRejected() {

        var filter = new AnalyticsFilter(TO, FROM, null, null);

        assertThatThrownBy(filter::validate).isInstanceOf(IllegalArgumentException.class);
    }
}
