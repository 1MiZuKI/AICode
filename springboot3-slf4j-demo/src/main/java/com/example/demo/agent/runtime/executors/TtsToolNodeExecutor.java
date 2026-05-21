package com.example.demo.agent.runtime.executors;

import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowNode;
import com.example.demo.agent.runtime.ExecutionContext;
import com.example.demo.agent.runtime.NodeExecutor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TtsToolNodeExecutor implements NodeExecutor {

    @Override
    public NodeType supports() {
        return NodeType.TOOL_TTS;
    }

    @Override
    public NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context) {
        String provider = stringConfig(node, "provider", "Mock Voice Studio");
        String voice = stringConfig(node, "voice", "Podcast Host");
        String playMode = stringConfig(node, "playMode", "browser_tts");

        context.state().put("audioText", input);
        return new NodeExecutionResult(
                node.id(),
                node.name(),
                node.type(),
                "SUCCESS",
                "音频节点已生成可播放语音任务",
                input,
                input,
                Map.of(
                        "provider", provider,
                        "voice", voice,
                        "playMode", playMode
                )
        );
    }

    private String stringConfig(WorkflowNode node, String key, String fallback) {
        if (node.config() == null) {
            return fallback;
        }
        Object value = node.config().get(key);
        return value instanceof String text && !text.isBlank() ? text : fallback;
    }
}
