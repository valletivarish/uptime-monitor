package com.varish.uptime.stream;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps the open SSE connections per team and pushes events to them.
 *
 * Connections live in this JVM's memory, so an event only reaches clients connected to the same
 * instance that ran the check. With more than one instance behind a load balancer this would
 * need Redis pub/sub to fan events out to every instance.
 */
@Component
public class SseBroadcaster {

    // The browser's EventSource reconnects by itself when this runs out.
    private static final long TIMEOUT_MS = Duration.ofMinutes(30).toMillis();

    private final Map<Long, List<SseEmitter>> emittersByTeam = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long teamId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        List<SseEmitter> emitters = emittersByTeam.computeIfAbsent(teamId, id -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        return emitter;
    }

    public void send(Long teamId, String eventName, Object data) {
        for (SseEmitter emitter : emittersByTeam.getOrDefault(teamId, List.of())) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (IOException | IllegalStateException e) {
                // Client went away; drop it so we stop trying.
                emittersByTeam.get(teamId).remove(emitter);
            }
        }
    }
}
