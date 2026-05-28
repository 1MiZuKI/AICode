package com.example.demo.agent.model;

import java.util.List;

public record ExecutionResult(
        String runId,
        String workflowId,
        String workflowName,
        String finalText,
        String audioText,
        String audioUrl,
        String audioMode,
        List<NodeExecutionResult> nodeResults,
        List<ExecutionLogEntry> logs
) {
}
