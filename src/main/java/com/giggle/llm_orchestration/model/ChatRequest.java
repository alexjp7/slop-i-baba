package com.giggle.llm_orchestration.model;

/**
 * Inbound chat request from the user.
 */
public record ChatRequest(
        String conversationId,
        String message
) {}
