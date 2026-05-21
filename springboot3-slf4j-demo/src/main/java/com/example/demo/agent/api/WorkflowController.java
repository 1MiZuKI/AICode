package com.example.demo.agent.api;

import com.example.demo.agent.model.DebugRunRequest;
import com.example.demo.agent.model.ExecutionResult;
import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.runtime.WorkflowExecutionService;
import com.example.demo.agent.runtime.WorkflowSamples;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowController(WorkflowExecutionService workflowExecutionService) {
        this.workflowExecutionService = workflowExecutionService;
    }

    @GetMapping("/sample")
    public WorkflowDefinition sampleWorkflow() {
        return WorkflowSamples.podcastDemo();
    }

    @PostMapping("/debug-run")
    public ExecutionResult debugRun(@RequestBody(required = false) DebugRunRequest request) {
        DebugRunRequest safeRequest = request == null
                ? new DebugRunRequest(WorkflowSamples.podcastDemo(), null)
                : request;
        return workflowExecutionService.debugRun(safeRequest);
    }
}
