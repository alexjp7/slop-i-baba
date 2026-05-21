package com.giggle.llm_orchestration.orchestrator;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LlmRoutingAgent;
import com.giggle.llm_orchestration.model.GraphEvent;
import com.giggle.llm_orchestration.model.OrchestrationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Orchestration service built on Spring AI Alibaba's {@link LlmRoutingAgent}.
 * <p>
 * The routing agent uses an LLM to dynamically choose which specialist sub-agent
 * (risk, incident, task) should handle the user's request. SSE events are broadcast
 * at every step via {@link GraphEventBroadcaster} for real-time UI visualization.
 */
@Service
public class OrchestrationService {
    private static final Logger log = LoggerFactory.getLogger(OrchestrationService.class);

    private final LlmRoutingAgent routingAgent;
    private final GraphEventBroadcaster broadcaster;

    public OrchestrationService(LlmRoutingAgent routingAgent,
                                GraphEventBroadcaster broadcaster) {
        this.routingAgent = routingAgent;
        this.broadcaster = broadcaster;
    }

    /**
     * Synchronous chat — blocks until orchestration completes.
     */
    public OrchestrationResponse chat(String conversationId, String message) {
        if (conversationId == null) conversationId = UUID.randomUUID().toString();
        return runOrchestration(conversationId, message);
    }

    /**
     * Async chat — fires orchestration in background, events streamed via SSE.
     */
    @Async
    public void chatAsync(String conversationId, String message) {
        try {
            runOrchestration(conversationId, message);
        } catch (Exception e) {
            log.error("Orchestration failed for {}", conversationId, e);
            broadcaster.broadcast(GraphEvent.error(conversationId, e.getMessage()));
        }
    }

    // ─── Core orchestration flow ──────────────────────────────────

    private OrchestrationResponse runOrchestration(String conversationId, String message) {
        log.info("Starting orchestration for conversation={}", conversationId);

        try {
            // ── NODE: orchestrator (LlmRoutingAgent — LLM-based routing) ──
            broadcaster.broadcast(GraphEvent.nodeStart(conversationId, "orchestrator",
                    "Analyzing request and selecting specialist agent"));

            // Set AOP context so tool calls broadcast SSE events
            ToolCallAspect.setContext(conversationId, "orchestrator");

            // ── GENUINE Alibaba LlmRoutingAgent.invoke() ──
            // The framework:
            //   1. Uses the LLM to analyze the user's request
            //   2. Reads sub-agent descriptions to pick the best match
            //   3. Executes the chosen sub-agent's ReAct loop (with tools)
            //   4. Returns the final OverAllState with all outputs
            Optional<OverAllState> result = routingAgent.invoke(message);

            broadcaster.broadcast(GraphEvent.nodeComplete(conversationId, "orchestrator",
                    "Routing decision made"));

            if (result.isEmpty()) {
                String fallback = "I wasn't able to process that request. Could you rephrase?";
                broadcaster.broadcast(GraphEvent.routing(conversationId, List.of(), "No result from router"));
                broadcaster.broadcast(GraphEvent.complete(conversationId, List.of(), fallback));
                broadcaster.complete(conversationId);
                return new OrchestrationResponse(conversationId, List.of(), fallback);
            }

            OverAllState state = result.get();

            // Determine which agent was invoked by checking output keys
            List<String> agentsUsed = new ArrayList<>();
            String finalResponse = "";

            if (state.value("risk_output").isPresent()) {
                agentsUsed.add("risk");
                finalResponse = extractText(state.value("risk_output").get(), finalResponse);
            }
            if (state.value("incident_output").isPresent()) {
                agentsUsed.add("incident");
                finalResponse = extractText(state.value("incident_output").get(), finalResponse);
            }
            if (state.value("task_output").isPresent()) {
                agentsUsed.add("task");
                finalResponse = extractText(state.value("task_output").get(), finalResponse);
            }
            if (state.value("general_output").isPresent()) {
                agentsUsed.add("general");
                finalResponse = extractText(state.value("general_output").get(), finalResponse);
            }

            // Fallback: try to get the last assistant message from the message history
            if (finalResponse.isEmpty()) {
                Optional<Object> messages = state.value("messages");
                if (messages.isPresent() && messages.get() instanceof List<?> msgList) {
                    for (int i = msgList.size() - 1; i >= 0; i--) {
                        Object msg = msgList.get(i);
                        if (msg instanceof AssistantMessage am && am.getText() != null && !am.getText().isBlank()) {
                            finalResponse = am.getText();
                            break;
                        }
                    }
                }
            }

            if (finalResponse.isEmpty()) {
                finalResponse = "Request processed successfully.";
            }

            // Broadcast routing and agent lifecycle events
            broadcaster.broadcast(GraphEvent.routing(conversationId, agentsUsed,
                    agentsUsed.isEmpty() ? "Direct response" : "Routed to: " + String.join(", ", agentsUsed)));

            for (int i = 0; i < agentsUsed.size(); i++) {
                String agent = agentsUsed.get(i);
                broadcaster.broadcast(GraphEvent.agentStart(conversationId, agent, i + 1, agentsUsed.size()));
                broadcaster.broadcast(GraphEvent.agentComplete(conversationId, agent, i + 1, agentsUsed.size()));
            }

            broadcaster.broadcast(GraphEvent.complete(conversationId, agentsUsed, finalResponse));
            broadcaster.complete(conversationId);

            return new OrchestrationResponse(conversationId, agentsUsed, finalResponse);

        } catch (Exception e) {
            log.error("Orchestration error for {}", conversationId, e);
            broadcaster.broadcast(GraphEvent.error(conversationId, e.getMessage()));
            broadcaster.complete(conversationId);
            return new OrchestrationResponse(conversationId, List.of(),
                    "An error occurred during processing: " + e.getMessage());
        } finally {
            ToolCallAspect.clearContext();
        }
    }

    private String extractText(Object output, String existing) {
        String text = "";
        if (output instanceof AssistantMessage am) {
            text = am.getText() != null ? am.getText() : "";
        } else if (output instanceof String s) {
            text = s;
        } else if (output != null) {
            text = output.toString();
        }
        if (existing.isEmpty()) return text;
        return existing + "\n\n---\n\n" + text;
    }
}
