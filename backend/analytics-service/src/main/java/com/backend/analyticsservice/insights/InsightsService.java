package com.backend.analyticsservice.insights;

import com.backend.analyticsservice.analysis.AnalyticsFilter;
import com.backend.analyticsservice.analysis.AnalyticsQueryRepository;
import com.backend.analyticsservice.analysis.ItemSort;
import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsightsService {

    static final int BASELINE_PERIODS = 3;

    private static final int ITEMS_CHECKED_FOR_PRICE_CHANGES = 50;

    private final AnalyticsQueryRepository queryRepository;

    public List<InsightDto> getInsights(Long userId, AnalyticsFilter requested) {

        requested.validate();

        AnalyticsFilter period = new AnalyticsFilter(requested.from(), requested.to(), null, null);
        SpendingSummaryDto summary = queryRepository.sumSpendingSummary(userId, period);

        if (summary.receiptCount() == 0) {
            return List.of();
        }

        LocalDate firstReceipt = queryRepository.findFirstReceiptDate(userId).orElse(null);

        InsightInputs inputs = new InsightInputs(
                summary.totalSpent(),
                summary.receiptCount(),
                queryRepository.sumSpendingByCategory(userId, period),
                baselineCategories(userId, period, firstReceipt),
                BASELINE_PERIODS,
                queryRepository.sumSpendingByStore(userId, period),
                storesBefore(userId, period, firstReceipt),
                queryRepository.findLargestReceipt(userId, period).orElse(null),
                queryRepository.findTopItems(userId, period, ItemSort.COUNT, ITEMS_CHECKED_FOR_PRICE_CHANGES)
        );

        return InsightRules.evaluate(inputs);
    }

    private List<CategorySpendDto> baselineCategories(Long userId, AnalyticsFilter period, LocalDate firstReceipt) {

        if (period.from() == null || period.to() == null || firstReceipt == null) {
            return null;
        }

        long days = ChronoUnit.DAYS.between(period.from(), period.to()) + 1;
        LocalDate baselineStart = period.from().minusDays(days * BASELINE_PERIODS);

        if (firstReceipt.isAfter(baselineStart)) {
            return null;
        }

        return queryRepository.sumSpendingByCategory(
                userId,
                new AnalyticsFilter(baselineStart, period.from().minusDays(1), null, null)
        );
    }

    private Set<String> storesBefore(Long userId, AnalyticsFilter period, LocalDate firstReceipt) {

        if (period.from() == null || firstReceipt == null || !firstReceipt.isBefore(period.from())) {
            return null;
        }

        List<StoreSpendDto> before = queryRepository.sumSpendingByStore(
                userId,
                new AnalyticsFilter(null, period.from().minusDays(1), null, null)
        );

        return before.stream()
                .map(StoreSpendDto::storeName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }
}
