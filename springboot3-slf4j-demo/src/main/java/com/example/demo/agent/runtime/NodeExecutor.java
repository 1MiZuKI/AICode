package com.example.demo.agent.runtime;

import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowNode;

public interface NodeExecutor {

    NodeType supports();

    NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context);
}
