package com.giggle.llm_orchestration.config;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.flow.agent.LlmRoutingAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.giggle.llm_orchestration.tools.incident.IncidentRootCauseTool;
import com.giggle.llm_orchestration.tools.incident.IncidentSimilarityTool;
import com.giggle.llm_orchestration.tools.incident.LodgeIncidentTool;
import com.giggle.llm_orchestration.tools.risk.RiskAssessmentTool;
import com.giggle.llm_orchestration.tools.risk.RiskResearchTool;
import com.giggle.llm_orchestration.tools.task.TaskAssignmentTool;
import com.giggle.llm_orchestration.tools.task.TaskCreationTool;
import com.giggle.llm_orchestration.tools.task.TaskPrioritizationTool;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Creates Spring AI Alibaba agent beans.
 * <p>
 * Architecture:
 * <ul>
 *   <li>{@link LlmRoutingAgent} — top-level orchestrator that uses the LLM to
 *       decide which specialist sub-agent to invoke based on the user's request.</li>
 *   <li>{@link ReactAgent} — each domain agent (risk, incident, task) runs a ReAct
 *       loop with its assigned tools.</li>
 * </ul>
 */
@Configuration
public class AgentConfiguration {

    // ── Risk Agent ──────────────────────────────────────────────

    @Bean
    public ReactAgent riskAgent(ChatModel chatModel,
                                 RiskAssessmentTool riskAssessmentTool,
                                 RiskResearchTool riskResearchTool) {
        return ReactAgent.builder()
                .name("risk_agent")
                .model(chatModel)
                .description("Risk management agent. Identifies risks, researches risk topics, "
                        + "performs gap analysis of controls versus risks, and suggests mitigations.")
                .instruction("""
                        You are a Risk Management specialist agent. Your role is to help users identify,
                        assess, and mitigate risks within their organization.

                        You have access to the following tools:
                        1. Risk & Control Assessment — performs gap analysis between risks and controls
                        2. Risk Research — researches risk topics and gathers relevant information

                        Guidelines:
                        - Always start by understanding the risk context before using tools
                        - Use the research tool to gather background information when needed
                        - Use the assessment tool to evaluate control adequacy
                        - Provide actionable recommendations based on findings
                        - Reference industry frameworks (ISO 31000, COSO ERM) where appropriate

                        User request: {input}
                        """)
                .tools(ToolCallbacks.from(riskAssessmentTool, riskResearchTool))
                .outputKey("risk_output")
                .saver(new MemorySaver())
                .build();
    }

    // ── Incident Agent ──────────────────────────────────────────

    @Bean
    public ReactAgent incidentAgent(ChatModel chatModel,
                                     LodgeIncidentTool lodgeIncidentTool,
                                     IncidentSimilarityTool incidentSimilarityTool,
                                     IncidentRootCauseTool incidentRootCauseTool) {
        return ReactAgent.builder()
                .name("incident_agent")
                .model(chatModel)
                .description("Incident management agent. Handles lodging new incidents, "
                        + "searching for similar past incidents, and performing root cause analysis.")
                .instruction("""
                        You are an Incident Management specialist agent. Your role is to help users
                        report, investigate, and analyze incidents.

                        You have access to the following tools:
                        1. Lodge Incident — creates a new incident record
                        2. Incident Similarity Search — finds similar past incidents
                        3. Incident Root Cause Analysis — performs RCA on an incident

                        Guidelines:
                        - When lodging an incident, gather title, description, and severity from the user
                        - Search for similar incidents to provide context and patterns
                        - Use RCA to identify probable root causes and recommend corrective actions
                        - Always classify incidents with appropriate severity levels

                        User request: {input}
                        """)
                .tools(ToolCallbacks.from(lodgeIncidentTool, incidentSimilarityTool, incidentRootCauseTool))
                .outputKey("incident_output")
                .saver(new MemorySaver())
                .build();
    }

    // ── Task Agent ──────────────────────────────────────────────

    @Bean
    public ReactAgent taskAgent(ChatModel chatModel,
                                 TaskCreationTool taskCreationTool,
                                 TaskAssignmentTool taskAssignmentTool,
                                 TaskPrioritizationTool taskPrioritizationTool) {
        return ReactAgent.builder()
                .name("task_agent")
                .model(chatModel)
                .description("Task management agent. Handles creating tasks, assigning tasks "
                        + "to team members, and prioritizing tasks.")
                .instruction("""
                        You are a Task Management specialist agent. Your role is to help users
                        create, assign, and prioritize tasks.

                        You have access to the following tools:
                        1. Task Creation — creates a new task with title, description, and due date
                        2. Task Assignment — assigns a task to a specific user
                        3. Task Prioritization — sets priority level for a task

                        Guidelines:
                        - When creating tasks, ensure clear titles and actionable descriptions
                        - Suggest appropriate due dates if not specified
                        - Recommend priority levels based on context and urgency
                        - Support compound operations (e.g. create + assign + prioritize in one flow)

                        User request: {input}
                        """)
                .tools(ToolCallbacks.from(taskCreationTool, taskAssignmentTool, taskPrioritizationTool))
                .outputKey("task_output")
                .saver(new MemorySaver())
                .build();
    }

    // ── General Agent (no tools — direct conversation) ──────────

    /**
     * Lightweight agent with no tools for handling greetings, general questions,
     * and anything that doesn't map to a specialist domain.
     */
    @Bean
    public ReactAgent generalAgent(ChatModel chatModel) {
        return ReactAgent.builder()
                .name("general_agent")
                .model(chatModel)
                .description("General-purpose conversational agent. Handles greetings, "
                        + "general questions, platform explanations, and anything that "
                        + "does not require specialist risk, incident, or task tools.")
                .instruction("""
                        You are a helpful assistant for an enterprise risk management platform.
                        You do NOT have access to any tools. Answer the user's question directly
                        using your general knowledge. Be concise and helpful.

                        If the user is asking about something that would be better handled by
                        one of our specialist agents (risk, incident, or task management),
                        let them know they can ask for that specifically.

                        User request: {input}
                        """)
                .outputKey("general_output")
                .saver(new MemorySaver())
                .build();
    }

    // ── LLM Routing Agent (top-level orchestrator) ──────────────

    /**
     * The LlmRoutingAgent uses an LLM to analyze the user's request and intelligently
     * route to the most appropriate specialist agent. The LLM reads each sub-agent's
     * description to decide which one should handle the request.
     */
    @Bean
    public LlmRoutingAgent routingAgent(ChatModel chatModel,
                                         ReactAgent riskAgent,
                                         ReactAgent incidentAgent,
                                         ReactAgent taskAgent,
                                         ReactAgent generalAgent) {
        return LlmRoutingAgent.builder()
                .name("orchestrator_router")
                .description("Top-level orchestrator for an enterprise risk management platform. "
                        + "Routes user requests to the correct specialist agent.")
                .model(chatModel)
                .systemPrompt("""
                        You are the intelligent orchestrator for an enterprise risk management platform.
                        Your job is to analyze the user's request and route it to the SINGLE most appropriate agent.

                        ## Available Agents

                        ### risk_agent
                        - **Capabilities**: Risk identification, risk research, gap analysis of controls vs risks
                        - **Use when**: User asks about risks, compliance, controls, mitigations, ISO 31000, COSO

                        ### incident_agent
                        - **Capabilities**: Lodge incidents, find similar incidents, root cause analysis
                        - **Use when**: User reports an issue, outage, breach, wants RCA, needs incident investigation

                        ### task_agent
                        - **Capabilities**: Create tasks, assign tasks, prioritize tasks
                        - **Use when**: User wants to create, assign, or prioritize work items

                        ### general_agent
                        - **Capabilities**: General conversation, greetings, platform explanations
                        - **Use when**: User says hello, asks general questions, or asks something that
                          does NOT clearly fit risk, incident, or task management

                        ## Decision Rules
                        1. Analyze the user's intent carefully
                        2. Route to the single best-matching agent
                        3. If the request spans multiple domains, prefer the PRIMARY intent
                        4. When in doubt (greetings, vague questions, off-topic), route to general_agent

                        ## Response Format
                        Return ONLY the agent name (risk_agent, incident_agent, task_agent, or general_agent).
                        Do not include any other text or explanation.
                        """)
                .subAgents(List.of(riskAgent, incidentAgent, taskAgent, generalAgent))
                .build();
    }
}
