package com.backend.kvitt.events;

/**
 * The event types carried in {@link ReceiptEvent#getEventType()}. These strings are part of the
 * wire format on the receipt-events topic, so changing one is a breaking change for every consumer.
 */
public final class ReceiptEventTypes {

    public static final String CREATED = "ReceiptCreated";
    public static final String UPDATED = "ReceiptUpdated";
    public static final String DELETED = "ReceiptDeleted";

    private ReceiptEventTypes() {
    }
}
