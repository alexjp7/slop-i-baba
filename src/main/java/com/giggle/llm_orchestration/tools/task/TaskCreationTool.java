package com.giggle.llm_orchestration.tools.task;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Tool for creating tasks.
 */
@Component
public class TaskCreationTool {

    @Tool(description = "Create a new task in the task management system. "
            + "Returns the created task with its ID and details.")
    public String createTask(
            @ToolParam(description = "Title of the task") String title,
            @ToolParam(description = "Detailed description of what needs to be done") String description,
            @ToolParam(description = "Due date in ISO format, e.g. 2025-06-01") String dueDate) {

        String taskId = "TASK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        return """
                Task Created Successfully
                =========================
                Task ID: %s
                Title: %s
                Description: %s
                Due Date: %s
                Status: TODO
                Priority: MEDIUM (default)

                The task is ready to be assigned and prioritized.
                """.formatted(taskId, title, description, dueDate);
    }
}
