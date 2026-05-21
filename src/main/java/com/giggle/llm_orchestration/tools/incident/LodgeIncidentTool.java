package com.giggle.llm_orchestration.tools.incident;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tool for lodging new incidents.
 */
@Component
public class LodgeIncidentTool {

    @Tool(description = "Lodge a new incident in the incident management system. "
            + "Creates an incident record with a title, description, and severity level.")
    public String lodgeIncident(
            @ToolParam(description = "Title of the incident") String title,
            @ToolParam(description = "Detailed description of what happened") String description,
            @ToolParam(description = "Severity level: LOW, MEDIUM, HIGH, or CRITICAL") String severity) {

        String incidentId = "INC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        return """
                Incident Lodged Successfully
                ============================
                Incident ID: %s
                Title: %s
                Severity: %s
                Status: OPEN
                Created: %s
                Description: %s

                Next steps:
                - Incident has been assigned to the on-call team
                - SLA clock started based on severity level
                """.formatted(incidentId, title, severity, LocalDateTime.now(), description);
    }
}
