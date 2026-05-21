package com.example.demo.agent.model;

import java.util.List;

public record WorkflowDefinition(
        String id,
        String name,
        String description,
        List<WorkflowNode> nodes,
        List<WorkflowEdge> edges
) {
}
