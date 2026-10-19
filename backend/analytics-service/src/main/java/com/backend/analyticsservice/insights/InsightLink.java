package com.backend.analyticsservice.insights;

import java.time.LocalDate;

public record InsightLink(
        String category,
        String store,
        String item,
        LocalDate from,
        LocalDate to
) {

    static InsightLink category(String category) {
        return new InsightLink(category, null, null, null, null);
    }

    static InsightLink store(String store) {
        return new InsightLink(null, store, null, null, null);
    }

    static InsightLink item(String item) {
        return new InsightLink(null, null, item, null, null);
    }

    static InsightLink storeOnDay(String store, LocalDate day) {
        return new InsightLink(null, store, null, day, day);
    }
}
