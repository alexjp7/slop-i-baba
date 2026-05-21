package com.giggle.llm_orchestration.controller;

import com.giggle.llm_orchestration.model.ChatRequest;
import com.giggle.llm_orchestration.model.OrchestrationResponse;
import com.giggle.llm_orchestration.orchestrator.GraphEventBroadcaster;
import com.giggle.llm_orchestration.orchestrator.OrchestrationService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller that exposes the multi-agent orchestration endpoints.
 * Provides both synchronous and asynchronous (SSE-streamed) chat modes.
 */
@RestController
@RequestMapping("/api")
public class OrchestrationController {

    private final OrchestrationService orchestrationService;
    private final GraphEventBroadcaster eventBroadcaster;

    public OrchestrationController(OrchestrationService orchestrationService,
                                    GraphEventBroadcaster eventBroadcaster) {
        this.orchestrationService = orchestrationService;
        this.eventBroadcaster = eventBroadcaster;
    }

    /**
     * Synchronous chat endpoint — blocks until orchestration completes.
     */
    @PostMapping("/chat")
    public OrchestrationResponse chat(@RequestBody ChatRequest request) {
        String conversationId = request.conversationId() != null
                ? request.conversationId()
                : UUID.randomUUID().toString();
        return orchestrationService.chat(conversationId, request.message());
    }

    /**
     * Async chat endpoint — returns immediately with a conversationId.
     * The client should subscribe to the SSE endpoint to receive progress events.
     */
    @PostMapping("/chat/async")
    public Map<String, String> chatAsync(@RequestBody ChatRequest request) {
        String conversationId = request.conversationId() != null
                ? request.conversationId()
                : UUID.randomUUID().toString();

        // Fire-and-forget — events will be broadcast via SSE
        orchestrationService.chatAsync(conversationId, request.message());

        return Map.of("conversationId", conversationId, "status", "processing");
    }

    /**
     * SSE endpoint for receiving real-time graph execution events.
     * The client subscribes here after calling /chat/async.
     */
    @GetMapping(value = "/graph/events/{conversationId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter graphEvents(@PathVariable String conversationId) {
        return eventBroadcaster.register(conversationId);
    }
}
