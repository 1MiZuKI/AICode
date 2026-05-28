package com.example.demo.agent.api;

import com.example.demo.agent.model.DebugRunRequest;
import com.example.demo.agent.model.ExecutionResult;
import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.model.WorkflowSummary;
import com.example.demo.agent.runtime.WorkflowExecutionService;
import com.example.demo.agent.runtime.WorkflowRepository;
import com.example.demo.agent.runtime.WorkflowSamples;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowExecutionService workflowExecutionService;
    private final WorkflowRepository workflowRepository;

    public WorkflowController(
            WorkflowExecutionService workflowExecutionService,
            WorkflowRepository workflowRepository
    ) {
        this.workflowExecutionService = workflowExecutionService;
        this.workflowRepository = workflowRepository;
    }

    @GetMapping
    public List<WorkflowSummary> listWorkflows() {
        return workflowRepository.findAllSummaries();
    }

    @GetMapping("/{id}")
    public WorkflowDefinition getWorkflow(@PathVariable String id) {
        return workflowRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
    }

    @GetMapping("/sample")
    public WorkflowDefinition sampleWorkflow() {
        return WorkflowSamples.podcastDemo();
    }

    @PostMapping
    public WorkflowDefinition saveWorkflow(@RequestBody WorkflowDefinition workflow) {
        WorkflowDefinition safeWorkflow = new WorkflowDefinition(
                workflow.id() == null || workflow.id().isBlank() ? "wf-" + UUID.randomUUID() : workflow.id(),
                workflow.name() == null || workflow.name().isBlank() ? "未命名工作流" : workflow.name(),
                workflow.description() == null ? "" : workflow.description(),
                workflow.nodes(),
                workflow.edges()
        );
        return workflowRepository.save(safeWorkflow);
    }

    @PostMapping("/debug-run")
    public ExecutionResult debugRun(@RequestBody(required = false) DebugRunRequest request) {
        DebugRunRequest safeRequest = request == null
                ? new DebugRunRequest(WorkflowSamples.podcastDemo(), null)
                : request;
        return workflowExecutionService.debugRun(safeRequest);
    }
}
