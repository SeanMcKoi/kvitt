package com.backend.notificationservice.stream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The open Server-Sent Events streams on this instance, by user. The stream only says
 * "something changed"; the browser then reloads the list with GET /api/notifications, which
 * stays the source of truth (and the fallback when the stream is down).
 */
@Slf4j
@Component
public class NotificationStreams {

    private final Map<Long, Set<SseEmitter>> emittersByUser = new ConcurrentHashMap<>();
    private final long timeoutMillis;

    public NotificationStreams(
            @Value("${kvitt.notifications.stream-timeout:30m}") Duration timeout
    ) {
        this.timeoutMillis = timeout.toMillis();
    }

    public SseEmitter open(Long userId) {
        // The browser reconnects when the stream times out, so old connections don't pile up
        SseEmitter emitter = new SseEmitter(timeoutMillis);

        Set<SseEmitter> emitters =
                emittersByUser.computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet());
        emitters.add(emitter);

        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());

        // Tells the browser the stream is live, so it reloads anything it missed while connecting
        send(userId, emitter, SseEmitter.event().name("ready").data("ready"));

        return emitter;
    }

    public void notifyUser(Long userId) {
        Set<SseEmitter> emitters = emittersByUser.get(userId);

        if (emitters == null) {
            return;
        }

        for (SseEmitter emitter : emitters) {
            send(userId, emitter, SseEmitter.event().name("changed").data("changed"));
        }
    }

    // Proxies and the gateway close connections that stay silent,
    // and a write is the only way to notice a client that went away.
    @Scheduled(fixedRateString = "${kvitt.notifications.heartbeat-interval:20s}")
    public void heartbeat() {
        emittersByUser.forEach((userId, emitters) -> {
            for (SseEmitter emitter : emitters) {
                send(userId, emitter, SseEmitter.event().comment("keep-alive"));
            }
        });
    }

    int openStreamCount() {
        return emittersByUser.values().stream().mapToInt(Set::size).sum();
    }

    private void send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException e) {
            // The client disconnected
            remove(userId, emitter);
            emitter.completeWithError(e);
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        emittersByUser.computeIfPresent(userId, (id, emitters) -> {
            emitters.remove(emitter);
            return emitters.isEmpty() ? null : emitters;
        });
    }
}
