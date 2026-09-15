package com.backend.analyticsservice.events;

public interface EventReceiver {

    void onReceiptCreated(ReceiptEvent event);

    void onReceiptUpdated(ReceiptEvent event);

    void onReceiptDeleted(ReceiptEvent event);
}
