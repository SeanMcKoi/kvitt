package com.backend.receiptservice.ocr.parser;

public enum Merchants {
    KIWI("KIWI"),
    REMA_1000("REMA 1000"),
    MENY("MENY"),
    COOP_MEGA("COOP MEGA"),
    COOP_PRIX("COOP PRIX"),
    COOP_EXTRA("COOP EXTRA"),
    COOP_OBS("COOP OBS"),
    BUNNPRIS("BUNNPRIS"),
    EUROPRIS("EUROPRIS"),
    SPAR("SPAR"),
    JOKER("JOKER"),
    INNOM("INNOM"),
    MATKROKEN("MATKROKEN"),
    JACOB("JACOBS");

    private final String value;

    Merchants(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
