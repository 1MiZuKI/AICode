package com.example.demo.agent.model;

import java.util.Map;

public record NodeExecutionResult(
        String nodeId,
        String nodeName,
        NodeType nodeType,
        String status,
        String summary,
        String outputText,
        String audioText,
        String audioUrl,
        Map<String, Object> metadata
) {
}
