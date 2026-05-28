package com.example.demo.agent.model;

public record WorkflowSummary(
        String id,
        String name,
        String description,
        int nodeCount
) {
}
