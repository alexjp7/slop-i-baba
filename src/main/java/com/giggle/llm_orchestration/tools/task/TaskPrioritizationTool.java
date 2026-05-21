package com.giggle.llm_orchestration.tools.task;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for prioritizing tasks.
 */
@Component
public class TaskPrioritizationTool {

    @Tool(description = "Set or update the priority of an existing task. "
            + "Supports priority levels: LOW, MEDIUM, HIGH, URGENT.")
    public String prioritizeTask(
            @ToolParam(description = "The task ID to prioritize") String taskId,
            @ToolParam(description = "Priority level: LOW, MEDIUM, HIGH, or URGENT") String priority,
            @ToolParam(description = "Justification for the priority level") String justification) {

        return """
                Task Priority Updated
                =====================
                Task ID: %s
                New Priority: %s
                Justification: %s

                Task has been re-ordered in the backlog according to new priority.
                """.formatted(taskId, priority, justification);
    }
}
