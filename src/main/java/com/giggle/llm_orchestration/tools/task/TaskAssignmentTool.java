package com.giggle.llm_orchestration.tools.task;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

/**
 * Tool for assigning tasks to users.
 */
@Component
public class TaskAssignmentTool {

    @Tool(description = "Assign an existing task to a user. "
            + "Updates the task record with the assignee information.")
    public String assignTask(
            @ToolParam(description = "The task ID to assign") String taskId,
            @ToolParam(description = "The username or email of the person to assign the task to") String assignee) {

        return """
                Task Assignment Updated
                =======================
                Task ID: %s
                Assigned To: %s
                Status: IN_PROGRESS

                Notification sent to %s.
                """.formatted(taskId, assignee, assignee);
    }
}
