package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.DailySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlyCategorySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.PricePointDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.analysis.dto.TopItemDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    static final int MAX_TOP_ITEMS = 50;

    private final AnalyticsQueryRepository queryRepository;

    public SpendingSummaryDto getSummary(Long userId, AnalyticsFilter filter) {

        filter.validate();

        SpendingSummaryDto summary = queryRepository.sumSpendingSummary(userId, filter);

        return new SpendingSummaryDto(
                summary.receiptCount(),
                summary.totalSpent() != null ? summary.totalSpent() : BigDecimal.ZERO,
                summary.itemCount()
        );
    }

    public List<CategorySpendDto> getSpendingByCategory(Long userId, AnalyticsFilter filter) {

        filter.validate();

        return queryRepository.sumSpendingByCategory(userId, filter);
    }

    public List<StoreSpendDto> getSpendingByStore(Long userId, AnalyticsFilter filter) {

        filter.validate();

        return queryRepository.sumSpendingByStore(userId, filter);
    }

    public List<MonthlySpendDto> getSpendingByMonth(Long userId, AnalyticsFilter filter) {

        filter.validate();

        return queryRepository.sumSpendingByMonth(userId, filter);
    }

    public List<MonthlyCategorySpendDto> getSpendingByMonthAndCategory(Long userId, AnalyticsFilter filter) {

        filter.validate();

        return queryRepository.sumSpendingByMonthAndCategory(userId, filter);
    }

    public List<DailySpendDto> getSpendingByDay(Long userId, AnalyticsFilter filter) {

        filter.validate();

        return queryRepository.sumSpendingByDay(userId, filter);
    }

    public List<TopItemDto> getTopItems(Long userId, AnalyticsFilter filter, ItemSort sort, int limit) {

        filter.validate();

        if (limit < 1 || limit > MAX_TOP_ITEMS) {
            throw new IllegalArgumentException("'limit' must be between 1 and " + MAX_TOP_ITEMS);
        }

        return queryRepository.findTopItems(userId, filter, sort, limit);
    }

    public List<PricePointDto> getPriceHistory(Long userId, String itemName) {

        if (itemName == null || itemName.isBlank()) {
            throw new IllegalArgumentException("'name' is required");
        }

        return queryRepository.findPriceHistory(userId, itemName);
    }
}
