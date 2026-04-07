package com.vnova.core.agent.dto;

/**
 * Response payload mapping the 202 Accepted return for agent execution triggers.
 */
public record AgentExecutionResponse(
    String executionId
) {}
