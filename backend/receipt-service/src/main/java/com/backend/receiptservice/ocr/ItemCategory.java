package com.backend.receiptservice.ocr;

public enum ItemCategory {
    FRUIT_AND_VEGETABLES,
    MEAT_AND_POULTRY,
    FISH_AND_SEAFOOD,
    DAIRY_AND_EGGS,
    BAKERY,
    PANTRY,
    FROZEN_FOOD,
    SNACKS_AND_SWEETS,
    BEVERAGES,
    ALCOHOL,
    HOUSEHOLD,
    PERSONAL_CARE,
    BABY_PRODUCTS,
    PETS,
    DEPOSIT,
    /** Anything that cannot be classified reliably, including deposit (pant) lines. */
    OTHER
}
