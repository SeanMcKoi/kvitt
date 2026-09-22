package com.backend.analyticsservice.events;

import com.backend.kvitt.events.ReceiptEvent;

public interface EventReceiver {

    void onReceiptCreated(ReceiptEvent event);

    void onReceiptUpdated(ReceiptEvent event);

    void onReceiptDeleted(ReceiptEvent event);
}
