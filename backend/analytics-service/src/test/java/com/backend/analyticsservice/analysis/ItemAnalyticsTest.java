package com.backend.analyticsservice.analysis;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItemAnalyticsTest {

    @Test
    void sortParsesIgnoringCaseAndSpaces() {

        assertThat(ItemSort.from("spend")).isEqualTo(ItemSort.SPEND);
        assertThat(ItemSort.from(" COUNT ")).isEqualTo(ItemSort.COUNT);
    }

    @Test
    void unknownSortIsRejected() {

        assertThatThrownBy(() -> ItemSort.from("price"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void averageUnitPriceIsWeightedByQuantity() {

        var average = AnalyticsQueryRepository.averageUnitPrice(new BigDecimal("36.00"), new BigDecimal("3"));

        assertThat(average).isEqualByComparingTo("12.00");
    }

    @Test
    void averageUnitPriceIsNullWithoutQuantity() {

        assertThat(AnalyticsQueryRepository.averageUnitPrice(new BigDecimal("10"), BigDecimal.ZERO)).isNull();
        assertThat(AnalyticsQueryRepository.averageUnitPrice(null, BigDecimal.ONE)).isNull();
    }

    @Test
    void extraConditionAddsItsParamWithoutTouchingTheOriginal() {

        var base = AnalyticsQueryRepository.Predicates.of(7L, AnalyticsFilter.none());

        var narrowed = base.and("lower(trim(i.name)) = :itemName", "itemName", "melk");

        assertThat(narrowed.params()).containsEntry("itemName", "melk");
        assertThat(base.params()).doesNotContainKey("itemName");
    }
}
