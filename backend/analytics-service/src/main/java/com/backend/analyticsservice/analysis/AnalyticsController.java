package com.backend.analyticsservice.analysis;

import com.backend.analyticsservice.analysis.dto.CategorySpendDto;
import com.backend.analyticsservice.analysis.dto.MonthlySpendDto;
import com.backend.analyticsservice.analysis.dto.SpendingSummaryDto;
import com.backend.analyticsservice.analysis.dto.StoreSpendDto;
import com.backend.analyticsservice.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/me/summary")
    public ResponseEntity<SpendingSummaryDto> getSummary(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                analyticsService.getSummary(userId)
        );
    }

    @GetMapping("/me/by-category")
    public ResponseEntity<List<CategorySpendDto>> getSpendingByCategory(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByCategory(userId)
        );
    }

    @GetMapping("/me/by-store")
    public ResponseEntity<List<StoreSpendDto>> getSpendingByStore(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByStore(userId)
        );
    }

    @GetMapping("/me/by-month")
    public ResponseEntity<List<MonthlySpendDto>> getSpendingByMonth(
            @CurrentUserId Long userId
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByMonth(userId)
        );
    }
}
