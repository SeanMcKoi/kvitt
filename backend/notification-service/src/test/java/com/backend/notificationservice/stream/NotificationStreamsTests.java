package com.backend.notificationservice.stream;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class NotificationStreamsTests {

    private final NotificationStreams streams = new NotificationStreams(Duration.ofMinutes(30));

    @Test
    void tracksStreamsPerUser() {
        streams.open(1L);
        streams.open(1L);
        streams.open(2L);

        assertEquals(3, streams.openStreamCount());
        assertDoesNotThrow(() -> streams.notifyUser(1L));
        assertDoesNotThrow(streams::heartbeat);
    }

    @Test
    void notifyingUserWithoutStreamsIsANoOp() {
        assertDoesNotThrow(() -> streams.notifyUser(42L));
    }
}
