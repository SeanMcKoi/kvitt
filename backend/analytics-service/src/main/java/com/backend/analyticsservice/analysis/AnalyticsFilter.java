package com.backend.analyticsservice.analysis;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record AnalyticsFilter(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        String category,
        String store
) {

    public AnalyticsFilter {
        category = blankToNull(category);
        store = blankToNull(store);
    }

    public static AnalyticsFilter none() {
        return new AnalyticsFilter(null, null, null, null);
    }

    public boolean hasCategory() {
        return category != null;
    }

    public void validate() {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' must be on or before 'to'");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
