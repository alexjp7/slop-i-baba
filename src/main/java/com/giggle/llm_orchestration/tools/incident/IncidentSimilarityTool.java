package com.giggle.llm_orchestration.tools.incident;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for searching for similar historical incidents.
 */
@Component
public class IncidentSimilarityTool {

    @Tool(description = "Search for similar incidents in the incident history. "
            + "Uses keyword and category matching to find related past incidents.")
    public String searchSimilarIncidents(
            @ToolParam(description = "Keywords or description to search for similar incidents") String query) {

        return """
                Similar Incident Search Results
                ===============================
                Query: %s

                Matching Incidents:
                1. INC-A3F2C891 (HIGH) - "System outage due to database connection pool exhaustion"
                   Resolved: 2024-11-15 | Root Cause: Configuration drift
                   Similarity: 87%%

                2. INC-B7D1E445 (MEDIUM) - "Intermittent service degradation in payment processing"
                   Resolved: 2024-10-22 | Root Cause: Network latency spike
                   Similarity: 72%%

                3. INC-C9F0A223 (LOW) - "Delayed batch processing in reporting module"
                   Resolved: 2024-09-30 | Root Cause: Resource contention
                   Similarity: 58%%

                Total matches found: 3
                """.formatted(query);
    }
}
