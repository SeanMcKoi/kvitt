package com.backend.analyticsservice.insights;

import com.backend.analyticsservice.analysis.AnalyticsFilter;
import com.backend.analyticsservice.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class InsightsController {

    private final InsightsService insightsService;

    @GetMapping("/me/insights")
    public ResponseEntity<List<InsightDto>> getInsights(
            @CurrentUserId Long userId,
            @ModelAttribute AnalyticsFilter filter
    ) {
        return ResponseEntity.ok(
                insightsService.getInsights(userId, filter)
        );
    }
}
