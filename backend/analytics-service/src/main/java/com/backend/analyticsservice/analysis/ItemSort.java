package com.backend.analyticsservice.analysis;

import java.util.Locale;

public enum ItemSort {

    SPEND,

    COUNT;

    public static ItemSort from(String value) {
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new IllegalArgumentException("'sort' must be 'spend' or 'count'");
        }
    }
}
