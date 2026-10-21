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
        SseEmitter emitter = new SseEmitter(timeoutMillis);

        Set<SseEmitter> emitters =
                emittersByUser.computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet());
        emitters.add(emitter);

        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(error -> remove.run());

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

    // Idle connections get closed by proxies, and only a write notices a client that went away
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
