package com.example.demo.agent.runtime.executors;

import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowNode;
import com.example.demo.agent.runtime.ExecutionContext;
import com.example.demo.agent.runtime.NodeExecutor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class UserInputNodeExecutor implements NodeExecutor {

    @Override
    public NodeType supports() {
        return NodeType.USER_INPUT;
    }

    @Override
    public NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context) {
        context.state().put("userInput", input);
        return new NodeExecutionResult(
                node.id(),
                node.name(),
                node.type(),
                "SUCCESS",
                "用户输入已注入执行上下文",
                input,
                null,
                null,
                Map.of("inputLength", input.length())
        );
    }
}
