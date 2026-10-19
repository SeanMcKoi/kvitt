package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.DailySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlyCategorySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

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
}
