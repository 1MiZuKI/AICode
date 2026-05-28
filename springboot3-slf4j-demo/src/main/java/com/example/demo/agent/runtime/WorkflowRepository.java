package com.example.demo.agent.runtime;

import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.model.WorkflowSummary;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class WorkflowRepository {

    private final Map<String, WorkflowDefinition> workflows = new ConcurrentHashMap<>();

    public WorkflowRepository() {
        save(WorkflowSamples.podcastDemo());
    }

    public List<WorkflowSummary> findAllSummaries() {
        return workflows.values().stream()
                .sorted(Comparator.comparing(WorkflowDefinition::name))
                .map(workflow -> new WorkflowSummary(
                        workflow.id(),
                        workflow.name(),
                        workflow.description(),
                        workflow.nodes() == null ? 0 : workflow.nodes().size()
                ))
                .toList();
    }

    public Optional<WorkflowDefinition> findById(String id) {
        return Optional.ofNullable(workflows.get(id)).map(this::copyWorkflow);
    }

    public WorkflowDefinition save(WorkflowDefinition workflow) {
        WorkflowDefinition normalized = normalize(workflow);
        workflows.put(normalized.id(), normalized);
        return copyWorkflow(normalized);
    }

    private WorkflowDefinition normalize(WorkflowDefinition workflow) {
        List<com.example.demo.agent.model.WorkflowNode> nodes = workflow.nodes() == null
                ? List.of()
                : workflow.nodes().stream()
                .map(node -> new com.example.demo.agent.model.WorkflowNode(
                        node.id(),
                        node.name(),
                        node.type(),
                        node.x(),
                        node.y(),
                        node.config() == null ? Map.of() : new LinkedHashMap<>(node.config())
                ))
                .toList();
        List<com.example.demo.agent.model.WorkflowEdge> edges = workflow.edges() == null
                ? List.of()
                : new ArrayList<>(workflow.edges());

        return new WorkflowDefinition(
                workflow.id(),
                workflow.name(),
                workflow.description(),
                nodes,
                edges
        );
    }

    private WorkflowDefinition copyWorkflow(WorkflowDefinition workflow) {
        return normalize(workflow);
    }
}
