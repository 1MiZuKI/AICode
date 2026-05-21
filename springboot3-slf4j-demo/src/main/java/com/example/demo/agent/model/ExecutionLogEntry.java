package com.example.demo.agent.model;

import java.time.Instant;

public record ExecutionLogEntry(
        Instant timestamp,
        String level,
        String nodeId,
        String nodeName,
        String message
) {
}
