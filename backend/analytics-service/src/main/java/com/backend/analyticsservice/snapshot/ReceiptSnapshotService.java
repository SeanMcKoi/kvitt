package com.backend.analyticsservice.snapshot;

import com.backend.analyticsservice.events.EventReceiver;
import com.backend.analyticsservice.events.ReceiptEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptSnapshotService implements EventReceiver {

    private final ReceiptSnapshotRepository snapshotRepository;

    @Override
    @Transactional
    public void onReceiptCreated(ReceiptEvent event) {
        upsertSnapshot(event);
    }

    @Override
    @Transactional
    public void onReceiptUpdated(ReceiptEvent event) {
        upsertSnapshot(event);
    }

    @Override
    @Transactional
    public void onReceiptDeleted(ReceiptEvent event) {
        deleteSnapshot(event);
    }

    private void upsertSnapshot(ReceiptEvent event) {

        ReceiptSnapshot snapshot = snapshotRepository
                .findById(event.getReceiptId())
                .orElseGet(ReceiptSnapshot::new);

        if (isStaleOrDuplicate(snapshot, event)) {
            log.info(
                    "Ignoring stale/duplicate event '{}' with ID: {} for receipt #{}",
                    event.getEventType(),
                    event.getEventId(),
                    event.getReceiptId()
            );
            return;
        }

        snapshot.setId(event.getReceiptId());
        snapshot.setUserId(event.getUserId());
        snapshot.setStoreName(event.getStoreName());
        snapshot.setReceiptDate(event.getReceiptDate());
        snapshot.setTotalAmount(event.getTotalAmount());
        snapshot.setLastEventId(event.getEventId());
        snapshot.setLastEventOccurredAt(event.getOccurredAt());

        snapshot.getItems().clear();

        if (event.getItems() != null) {
            for (ReceiptEvent.EventItem eventItem : event.getItems()) {

                ReceiptSnapshotItem item = new ReceiptSnapshotItem();

                item.setName(eventItem.getName());
                item.setQuantity(eventItem.getQuantity());
                item.setPrice(eventItem.getPrice());
                item.setCategory(eventItem.getCategory());
                item.setReceipt(snapshot);

                snapshot.getItems().add(item);
            }
        }

        snapshotRepository.save(snapshot);
    }

    private void deleteSnapshot(ReceiptEvent event) {

        snapshotRepository.findById(event.getReceiptId()).ifPresentOrElse(
                snapshot -> {

                    if (isStaleOrDuplicate(snapshot, event)) {
                        log.info(
                                "Ignoring stale/duplicate delete event with ID: {} for receipt #{}",
                                event.getEventId(),
                                event.getReceiptId()
                        );
                        return;
                    }

                    snapshotRepository.delete(snapshot);
                },
                () -> log.info(
                        "Ignoring delete event for unknown receipt #{}",
                        event.getReceiptId()
                )
        );
    }

    private boolean isStaleOrDuplicate(ReceiptSnapshot snapshot, ReceiptEvent event) {

        if (snapshot.getLastEventId() == null) {
            return false;
        }

        if (snapshot.getLastEventId().equals(event.getEventId())) {
            return true;
        }

        return snapshot.getLastEventOccurredAt() != null
                && event.getOccurredAt() != null
                && event.getOccurredAt().isBefore(snapshot.getLastEventOccurredAt());
    }
}
