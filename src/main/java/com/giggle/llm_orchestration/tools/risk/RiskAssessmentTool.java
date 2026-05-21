package com.giggle.llm_orchestration.tools.risk;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for performing risk and control gap analysis.
 */
@Component
public class RiskAssessmentTool {

    @Tool(description = "Perform a gap analysis of controls against identified risks. "
            + "Evaluates whether existing controls adequately mitigate the given risks "
            + "and identifies any gaps that need to be addressed.")
    public String assessRiskControls(
            @ToolParam(description = "Comma-separated list of identified risks") String risks,
            @ToolParam(description = "Comma-separated list of existing controls") String controls) {

        // Simulated gap analysis
        return """
                Risk & Control Gap Analysis Report
                ===================================
                Risks Assessed: %s
                Controls Evaluated: %s

                Findings:
                - Gap identified: Risk '%s' has no matching control.
                - Control effectiveness: 72%% coverage across assessed risks.
                - Recommendation: Implement additional controls for unmitigated risks.

                Status: GAPS_FOUND
                """.formatted(risks, controls,
                risks.contains(",") ? risks.split(",")[0].trim() : risks.trim());
    }
}
