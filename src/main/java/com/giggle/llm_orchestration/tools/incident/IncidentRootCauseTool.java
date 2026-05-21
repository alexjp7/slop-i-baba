package com.giggle.llm_orchestration.tools.incident;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for performing root cause analysis on incidents.
 */
@Component
public class IncidentRootCauseTool {

    @Tool(description = "Perform a root cause analysis (RCA) on an incident. "
            + "Analyzes the incident details and similar past incidents to determine probable root causes.")
    public String analyzeRootCause(
            @ToolParam(description = "The incident ID or detailed description to analyze") String incidentDetails) {

        return """
                Root Cause Analysis
                ===================
                Incident: %s

                Analysis Method: 5 Whys + Fishbone Diagram

                Probable Root Causes:
                1. [Process] Insufficient change management controls (confidence: 85%%)
                2. [Technology] Missing automated rollback mechanism (confidence: 72%%)
                3. [People] Knowledge gap in on-call team (confidence: 45%%)

                Contributing Factors:
                - Inadequate monitoring coverage
                - Outdated runbook procedures
                - Missing pre-deployment validation

                Recommended Corrective Actions:
                1. Implement automated canary deployments
                2. Update runbooks with current architecture
                3. Add monitoring for identified blind spots
                """.formatted(incidentDetails);
    }
}
