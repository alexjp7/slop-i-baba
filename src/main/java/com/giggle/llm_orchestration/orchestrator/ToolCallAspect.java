package com.giggle.llm_orchestration.orchestrator;

import com.giggle.llm_orchestration.model.GraphEvent;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * AOP aspect that intercepts all @Tool-annotated method calls.
 * Broadcasts TOOL_CALL events via SSE so the frontend can track
 * which tools are being invoked in real time.
 * <p>
 * Uses thread-local context set by the OrchestrationService to know
 * which conversation and agent the tool call belongs to.
 */
@Aspect
@Component
public class ToolCallAspect {
    private static final Logger log = LoggerFactory.getLogger(ToolCallAspect.class);
    private final GraphEventBroadcaster broadcaster;

    /** Thread-local conversation context for tool call events */
    private static final ThreadLocal<String> currentConversationId = new ThreadLocal<>();
    private static final ThreadLocal<String> currentAgentName = new ThreadLocal<>();

    public ToolCallAspect(GraphEventBroadcaster broadcaster) {
        this.broadcaster = broadcaster;
    }

    public static void setContext(String conversationId, String agentName) {
        currentConversationId.set(conversationId);
        currentAgentName.set(agentName);
    }

    public static void clearContext() {
        currentConversationId.remove();
        currentAgentName.remove();
    }

    /**
     * Intercept any method annotated with @Tool.
     * Broadcasts a TOOL_CALL event before invocation.
     */
    @Around("@annotation(org.springframework.ai.tool.annotation.Tool)")
    public Object aroundToolCall(ProceedingJoinPoint joinPoint) throws Throwable {
        String convId = currentConversationId.get();
        String agent = currentAgentName.get();

        if (convId != null) {
            String className = joinPoint.getTarget().getClass().getSimpleName();
            String methodName = joinPoint.getSignature().getName();
            String detail = "🔧 " + className + "." + methodName;
            broadcaster.broadcast(GraphEvent.toolCall(convId, agent, detail));
        }

        return joinPoint.proceed();
    }
}
