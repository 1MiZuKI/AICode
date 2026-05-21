package com.example.demo.agent.model;

import java.util.Map;

public record WorkflowNode(
        String id,
        String name,
        NodeType type,
        int x,
        int y,
        Map<String, Object> config
) {
}
