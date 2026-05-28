package com.example.demo.agent.api;

import com.example.demo.agent.model.DebugEvent;
import com.example.demo.agent.model.DebugRunRequest;
import com.example.demo.agent.model.ExecutionLogEntry;
import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.runtime.WorkflowExecutionService;
import com.example.demo.agent.runtime.WorkflowSamples;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowDebugStreamController {

    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowDebugStreamController(WorkflowExecutionService workflowExecutionService) {
        this.workflowExecutionService = workflowExecutionService;
    }

    @PostMapping(path = "/debug-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter debugStream(@RequestBody(required = false) DebugRunRequest request) {
        DebugRunRequest safeRequest = request == null
                ? new DebugRunRequest(WorkflowSamples.podcastDemo(), null)
                : request;
        WorkflowDefinition workflow = Optional.ofNullable(safeRequest.workflow())
                .orElseGet(WorkflowSamples::podcastDemo);
        String inputText = Optional.ofNullable(safeRequest.inputText())
                .map(String::trim)
                .filter(text -> !text.isEmpty())
                .orElse("请聊聊 AI Agent 工作流产品的构建思路。");

        SseEmitter emitter = new SseEmitter(0L);
        CompletableFuture.runAsync(() -> {
            try {
                workflowExecutionService.execute(workflow, inputText, event -> sendEvent(emitter, event));
                emitter.complete();
            } catch (Exception ex) {
                sendEvent(emitter, new DebugEvent(
                        "run-failed",
                        null,
                        ex.getMessage(),
                        workflow.id(),
                        null,
                        null,
                        null,
                        null,
                        new ExecutionLogEntry(Instant.now(), "ERROR", null, "workflow", ex.getMessage()),
                        null
                ));
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }

    private void sendEvent(SseEmitter emitter, DebugEvent event) {
        try {
            emitter.send(SseEmitter.event().name(event.type()).data(event));
        } catch (IOException ioException) {
            throw new IllegalStateException("Failed to send SSE event", ioException);
        }
    }
}
