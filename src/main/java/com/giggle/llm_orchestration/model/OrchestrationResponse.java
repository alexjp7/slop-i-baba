package com.giggle.llm_orchestration.model;

import java.util.List;

/**
 * Outbound response from the orchestration layer.
 * Contains a single synthesized response summarising the outcome of all agents involved.
 */
public record OrchestrationResponse(
        String conversationId,
        List<String> agentsUsed,
        String response
) {}
