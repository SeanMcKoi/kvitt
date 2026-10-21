package com.backend.analyticsservice.insights;

public record InsightDto(
        String type,
        String tone,
        String title,
        String detail,
        InsightLink link
) {
}
