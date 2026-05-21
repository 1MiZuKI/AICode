package com.example.demo.agent.runtime;

import com.example.demo.agent.model.ExecutionLogEntry;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExecutionContext {

    private final String runId;
    private final String inputText;
    private final Map<String, Object> state = new LinkedHashMap<>();
    private final List<ExecutionLogEntry> logs = new ArrayList<>();

    public ExecutionContext(String runId, String inputText) {
        this.runId = runId;
        this.inputText = inputText;
    }

    public String runId() {
        return runId;
    }

    public String inputText() {
        return inputText;
    }

    public Map<String, Object> state() {
        return state;
    }

    public List<ExecutionLogEntry> logs() {
        return logs;
    }

    public void log(String level, String nodeId, String nodeName, String message) {
        logs.add(new ExecutionLogEntry(Instant.now(), level, nodeId, nodeName, message));
    }
}
