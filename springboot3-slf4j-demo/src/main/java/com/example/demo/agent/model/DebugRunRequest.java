package com.example.demo.agent.model;

public record DebugRunRequest(
        WorkflowDefinition workflow,
        String inputText
) {
}
