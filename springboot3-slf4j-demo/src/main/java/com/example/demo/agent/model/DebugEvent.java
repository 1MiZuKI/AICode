package com.example.demo.agent.model;

public record DebugEvent(
        String type,
        String runId,
        String message,
        String workflowId,
        String nodeId,
        String nodeName,
        NodeType nodeType,
        NodeExecutionResult nodeResult,
        ExecutionLogEntry logEntry,
        ExecutionResult finalResult
) {
}
