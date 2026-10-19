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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<SpendingSummaryDto> getSummary(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSummary(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/by-category")
    public ResponseEntity<List<CategorySpendDto>> getSpendingByCategory(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByCategory(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/by-store")
    public ResponseEntity<List<StoreSpendDto>> getSpendingByStore(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByStore(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/by-month")
    public ResponseEntity<List<MonthlySpendDto>> getSpendingByMonth(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByMonth(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/by-month-category")
    public ResponseEntity<List<MonthlyCategorySpendDto>> getSpendingByMonthAndCategory(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByMonthAndCategory(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/by-day")
    public ResponseEntity<List<DailySpendDto>> getSpendingByDay(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                analyticsService.getSpendingByDay(userId, filter)
        );
    }

    @GetMapping("/user/{userId}/items/top")
    public ResponseEntity<List<TopItemDto>> getTopItems(
            @PathVariable Long userId,
            @ModelAttribute AnalyticsFilter filter,
            @RequestParam(defaultValue = "spend") String sort,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(
                analyticsService.getTopItems(userId, filter, ItemSort.from(sort), limit)
        );
    }

    @GetMapping("/user/{userId}/items/price-history")
    public ResponseEntity<List<PricePointDto>> getPriceHistory(
            @PathVariable Long userId,
            @RequestParam String name
    ) {
        return ResponseEntity.ok(
                analyticsService.getPriceHistory(userId, name)
        );
    }
}
