package com.giggle.llm_orchestration.model;

import java.time.Instant;
import java.util.List;

/**
 * Event emitted during graph execution to track node progression.
 * Streamed to the client via SSE.
 */
public record GraphEvent(
        /** Unique conversation this event belongs to */
        String conversationId,
        /** Type of event: NODE_START, NODE_COMPLETE, TOOL_CALL, ROUTING, COMPLETE, ERROR */
        String type,
        /** Name of the graph node (orchestrator, agent_executor, direct_response, synthesizer) */
        String node,
        /** Human-readable detail about what's happening */
        String detail,
        /** Which agents were selected (populated after routing) */
        List<String> agentsSelected,
        /** Current agent being executed (if in agent_executor) */
        String currentAgent,
        /** Index of current agent in the plan (0-based) */
        int agentIndex,
        /** Total agents in the plan */
        int agentTotal,
        /** Final response text (only on COMPLETE events) */
        String response,
        /** Timestamp */
        String timestamp
) {
    public static GraphEvent nodeStart(String conversationId, String node, String detail) {
        return new GraphEvent(conversationId, "NODE_START", node, detail,
                null, null, 0, 0, null, Instant.now().toString());
    }

    public static GraphEvent nodeComplete(String conversationId, String node, String detail) {
        return new GraphEvent(conversationId, "NODE_COMPLETE", node, detail,
                null, null, 0, 0, null, Instant.now().toString());
    }

    public static GraphEvent routing(String conversationId, List<String> agents, String reasoning) {
        return new GraphEvent(conversationId, "ROUTING", "orchestrator",
                reasoning, agents, null, 0, agents.size(), null, Instant.now().toString());
    }

    public static GraphEvent agentStart(String conversationId, String agentName, int index, int total) {
        return new GraphEvent(conversationId, "AGENT_START", "agent_executor",
                "Executing " + agentName + " agent", null, agentName, index, total, null, Instant.now().toString());
    }

    public static GraphEvent agentComplete(String conversationId, String agentName, int index, int total) {
        return new GraphEvent(conversationId, "AGENT_COMPLETE", "agent_executor",
                agentName + " agent completed", null, agentName, index, total, null, Instant.now().toString());
    }

    public static GraphEvent toolCall(String conversationId, String agentName, String detail) {
        return new GraphEvent(conversationId, "TOOL_CALL", "agent_executor",
                detail, null, agentName, 0, 0, null, Instant.now().toString());
    }

    public static GraphEvent clarification(String conversationId, String reasoning) {
        return new GraphEvent(conversationId, "CLARIFICATION", "clarification",
                reasoning, null, null, 0, 0, null, Instant.now().toString());
    }

    public static GraphEvent complete(String conversationId, List<String> agents, String response) {
        return new GraphEvent(conversationId, "COMPLETE", "end",
                "Processing complete", agents, null, 0, 0, response, Instant.now().toString());
    }

    public static GraphEvent error(String conversationId, String message) {
        return new GraphEvent(conversationId, "ERROR", "error",
                message, null, null, 0, 0, null, Instant.now().toString());
    }
}
