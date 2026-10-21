package com.backend.kvitt.events;

/**
 * Kafka topic names shared by producer and consumers.
 */
public final class KvittTopics {

    public static final String RECEIPT_EVENTS = "receipt-events";
    public static final String RECEIPT_SCAN_EVENTS = "receipt-scan-events";
    public static final String RECEIPT_SCAN_REQUESTS = "receipt-scan-requests";


     // Messages a consumer gives up on (after retries, or because they can't be deserialized)
     // are moved to the topic's dead-letter topic: the topic name plus this suffix.
    public static final String DEAD_LETTER_SUFFIX = ".DLT";

    private KvittTopics() {
    }
}
