package com.backend.analyticsservice.stats;

import com.backend.analyticsservice.stats.dto.CategorySpendDto;
import com.backend.analyticsservice.stats.dto.MonthlySpendDto;
import com.backend.analyticsservice.stats.dto.SpendingSummaryDto;
import com.backend.analyticsservice.stats.dto.StoreSpendDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class ReceiptStatsController {

    private final ReceiptStatsService receiptStatsService;

    @GetMapping("/user/{userId}/summary")
    public ResponseEntity<SpendingSummaryDto> getSummary(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                receiptStatsService.getSummary(userId)
        );
    }

    @GetMapping("/user/{userId}/by-category")
    public ResponseEntity<List<CategorySpendDto>> getSpendingByCategory(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                receiptStatsService.getSpendingByCategory(userId)
        );
    }

    @GetMapping("/user/{userId}/by-store")
    public ResponseEntity<List<StoreSpendDto>> getSpendingByStore(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                receiptStatsService.getSpendingByStore(userId)
        );
    }

    @GetMapping("/user/{userId}/by-month")
    public ResponseEntity<List<MonthlySpendDto>> getSpendingByMonth(
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(
                receiptStatsService.getSpendingByMonth(userId)
        );
    }
}
