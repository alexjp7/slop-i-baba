package com.giggle.llm_orchestration.orchestrator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.giggle.llm_orchestration.model.GraphEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages SSE connections per conversation and broadcasts graph events to all
 * connected listeners for a given conversation.
 */
@Component
public class GraphEventBroadcaster {
    private static final Logger log = LoggerFactory.getLogger(GraphEventBroadcaster.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    /** conversationId → active SSE emitter */
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * Register a new SSE emitter for a conversation.
     * Any previous emitter for that conversation is completed first.
     */
    public SseEmitter register(String conversationId) {
        SseEmitter existing = emitters.remove(conversationId);
        if (existing != null) {
            existing.complete();
        }

        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L); // 5 min timeout
        emitter.onCompletion(() -> emitters.remove(conversationId));
        emitter.onTimeout(() -> emitters.remove(conversationId));
        emitter.onError(e -> emitters.remove(conversationId));

        emitters.put(conversationId, emitter);
        return emitter;
    }

    /**
     * Send a graph event to the SSE stream for a conversation.
     * The event type is used as the SSE event name so the client can
     * attach specific listeners (e.g. NODE_START, AGENT_START, COMPLETE).
     */
    public void broadcast(GraphEvent event) {
        SseEmitter emitter = emitters.get(event.conversationId());
        if (emitter == null) return;

        try {
            String json = mapper.writeValueAsString(event);
            emitter.send(SseEmitter.event()
                    .name(event.type())
                    .data(json));
        } catch (Exception e) {
            log.warn("Failed to send event to {}: {}", event.conversationId(), e.getMessage());
            emitters.remove(event.conversationId());
        }
    }

    /**
     * Complete the SSE stream for a conversation.
     */
    public void complete(String conversationId) {
        SseEmitter emitter = emitters.remove(conversationId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception ignored) {
                // Client may have already disconnected
            }
        }
    }
}
