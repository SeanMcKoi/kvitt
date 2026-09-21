package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.snapshot.ReceiptSnapshotItemRepository;
import com.backend.analyticsservice.snapshot.ReceiptSnapshotRepository;
import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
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

    private final ReceiptSnapshotRepository snapshotRepository;
    private final ReceiptSnapshotItemRepository snapshotItemRepository;

    public SpendingSummaryDto getSummary(Long userId) {

        SpendingSummaryDto summary = snapshotRepository.sumSpendingSummary(userId);

        return new SpendingSummaryDto(
                summary.receiptCount(),
                summary.totalSpent() != null ? summary.totalSpent() : BigDecimal.ZERO
        );
    }

    public List<CategorySpendDto> getSpendingByCategory(Long userId) {
        return snapshotItemRepository.sumSpendingByCategory(userId);
    }

    public List<StoreSpendDto> getSpendingByStore(Long userId) {
        return snapshotRepository.sumSpendingByStore(userId);
    }

    public List<MonthlySpendDto> getSpendingByMonth(Long userId) {
        return snapshotRepository.sumSpendingByMonth(userId);
    }
}
