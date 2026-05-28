package com.example.demo.agent.runtime;

import com.example.demo.agent.model.DebugRunRequest;
import com.example.demo.agent.model.DebugEvent;
import com.example.demo.agent.model.ExecutionLogEntry;
import com.example.demo.agent.model.ExecutionResult;
import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.model.WorkflowEdge;
import com.example.demo.agent.model.WorkflowNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class WorkflowExecutionService {

    private final Map<NodeType, NodeExecutor> executors;

    public WorkflowExecutionService(List<NodeExecutor> executors) {
        this.executors = executors.stream()
                .collect(Collectors.toMap(NodeExecutor::supports, executor -> executor));
    }

    public ExecutionResult debugRun(DebugRunRequest request) {
        WorkflowDefinition workflow = Optional.ofNullable(request.workflow())
                .orElseGet(WorkflowSamples::podcastDemo);
        String inputText = Optional.ofNullable(request.inputText())
                .map(String::trim)
                .filter(text -> !text.isEmpty())
                .orElse("请聊聊 AI Agent 工作流产品的构建思路。");
        return execute(workflow, inputText);
    }

    public ExecutionResult execute(WorkflowDefinition workflow, String inputText) {
        return execute(workflow, inputText, event -> {
        });
    }

    public ExecutionResult execute(WorkflowDefinition workflow, String inputText, DebugEventPublisher publisher) {
        if (workflow.nodes() == null || workflow.nodes().isEmpty()) {
            throw new IllegalArgumentException("Workflow must contain at least one node.");
        }

        String runId = UUID.randomUUID().toString();
        ExecutionContext context = new ExecutionContext(runId, inputText);
        publisher.publish(new DebugEvent(
                "run-started",
                runId,
                "工作流开始执行",
                workflow.id(),
                null,
                null,
                null,
                null,
                null,
                null
        ));
        Map<String, WorkflowNode> nodeById = workflow.nodes().stream()
                .collect(Collectors.toMap(WorkflowNode::id, node -> node, (left, right) -> left, LinkedHashMap::new));
        Map<String, List<WorkflowEdge>> outgoing = workflow.edges() == null
                ? Map.of()
                : workflow.edges().stream().collect(Collectors.groupingBy(WorkflowEdge::source));

        WorkflowNode current = resolveStartNode(workflow.nodes());
        List<NodeExecutionResult> nodeResults = new ArrayList<>();
        Set<String> visited = new java.util.LinkedHashSet<>();
        String currentPayload = inputText;
        String finalText = inputText;
        String audioText = null;
        String audioUrl = null;
        String audioMode = "none";

        while (current != null) {
            if (!visited.add(current.id())) {
                throw new IllegalStateException("Cycle detected in workflow at node " + current.id());
            }

            ExecutionLogEntry startLog = new ExecutionLogEntry(
                    java.time.Instant.now(),
                    "INFO",
                    current.id(),
                    current.name(),
                    "开始执行节点"
            );
            context.logs().add(startLog);
            publisher.publish(new DebugEvent(
                    "node-started",
                    runId,
                    "节点开始执行",
                    workflow.id(),
                    current.id(),
                    current.name(),
                    current.type(),
                    null,
                    startLog,
                    null
            ));
            NodeExecutor executor = executors.get(current.type());
            if (executor == null) {
                throw new IllegalStateException("No executor registered for node type " + current.type());
            }

            NodeExecutionResult result = executor.execute(current, currentPayload, context);
            nodeResults.add(result);

            if (result.outputText() != null && !result.outputText().isBlank()) {
                currentPayload = result.outputText();
                finalText = result.outputText();
            }
            if (result.audioText() != null && !result.audioText().isBlank()) {
                audioText = result.audioText();
            }
            if (result.audioUrl() != null && !result.audioUrl().isBlank()) {
                audioUrl = result.audioUrl();
            }
            Object mode = result.metadata() == null ? null : result.metadata().get("playMode");
            if (mode instanceof String modeText && !modeText.isBlank()) {
                audioMode = modeText;
            }

            ExecutionLogEntry finishLog = new ExecutionLogEntry(
                    java.time.Instant.now(),
                    "INFO",
                    current.id(),
                    current.name(),
                    result.summary()
            );
            context.logs().add(finishLog);
            publisher.publish(new DebugEvent(
                    "node-completed",
                    runId,
                    result.summary(),
                    workflow.id(),
                    current.id(),
                    current.name(),
                    current.type(),
                    result,
                    finishLog,
                    null
            ));
            if (current.type() == NodeType.END) {
                break;
            }
            current = resolveNextNode(current, outgoing, nodeById);
        }

        ExecutionResult executionResult = new ExecutionResult(
                runId,
                workflow.id(),
                workflow.name(),
                finalText,
                audioText,
                audioUrl,
                audioMode,
                nodeResults,
                context.logs()
        );
        publisher.publish(new DebugEvent(
                "run-completed",
                runId,
                "工作流执行完成",
                workflow.id(),
                null,
                null,
                null,
                null,
                null,
                executionResult
        ));
        return executionResult;
    }

    private WorkflowNode resolveStartNode(List<WorkflowNode> nodes) {
        return nodes.stream()
                .filter(node -> node.type() == NodeType.USER_INPUT)
                .findFirst()
                .orElseGet(() -> nodes.stream()
                        .min(Comparator.comparingInt(WorkflowNode::x))
                        .orElseThrow());
    }

    private WorkflowNode resolveNextNode(
            WorkflowNode current,
            Map<String, List<WorkflowEdge>> outgoing,
            Map<String, WorkflowNode> nodeById
    ) {
        List<WorkflowEdge> edges = outgoing.get(current.id());
        if (edges == null || edges.isEmpty()) {
            return null;
        }

        WorkflowEdge nextEdge = edges.stream()
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (nextEdge == null) {
            return null;
        }
        return nodeById.get(nextEdge.target());
    }
}
