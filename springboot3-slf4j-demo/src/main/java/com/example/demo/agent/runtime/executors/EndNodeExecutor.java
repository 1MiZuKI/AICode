package com.example.demo.agent.runtime.executors;

import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowNode;
import com.example.demo.agent.runtime.ExecutionContext;
import com.example.demo.agent.runtime.NodeExecutor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class EndNodeExecutor implements NodeExecutor {

    @Override
    public NodeType supports() {
        return NodeType.END;
    }

    @Override
    public NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context) {
        return new NodeExecutionResult(
                node.id(),
                node.name(),
                node.type(),
                "SUCCESS",
                "工作流执行完成",
                input,
                null,
                null,
                Map.of("final", true)
        );
    }
}
