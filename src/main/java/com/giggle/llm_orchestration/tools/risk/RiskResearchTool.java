package com.giggle.llm_orchestration.tools.risk;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for researching and gathering information about risks.
 */
@Component
public class RiskResearchTool {

    @Tool(description = "Research and gather information about a specific risk topic. "
            + "Returns relevant risk data, industry benchmarks, and historical context.")
    public String researchRisk(
            @ToolParam(description = "The risk topic or category to research") String topic) {

        return """
                Risk Research Report
                ====================
                Topic: %s

                Key Findings:
                - Industry prevalence: This risk category affects approximately 65%% of organizations.
                - Trend: Risk exposure has increased 15%% year-over-year.
                - Regulatory context: Relevant frameworks include ISO 31000, COSO ERM.
                - Historical incidents: 3 major incidents reported in the last 12 months.

                Recommended mitigations:
                1. Implement continuous monitoring
                2. Establish risk appetite thresholds
                3. Conduct quarterly risk reviews
                """.formatted(topic);
    }
}
