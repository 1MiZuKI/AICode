package com.example.demo.agent.runtime.executors;

import com.example.demo.agent.model.NodeExecutionResult;
import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowNode;
import com.example.demo.agent.runtime.ExecutionContext;
import com.example.demo.agent.runtime.NodeExecutor;
import com.example.demo.agent.runtime.openai.OpenAiGateway;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TtsToolNodeExecutor implements NodeExecutor {

    private final OpenAiGateway openAiGateway;

    public TtsToolNodeExecutor(OpenAiGateway openAiGateway) {
        this.openAiGateway = openAiGateway;
    }

    @Override
    public NodeType supports() {
        return NodeType.TOOL_TTS;
    }

    @Override
    public NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context) {
        String provider = stringConfig(node, "provider", "OpenAI Audio API");
        String voice = stringConfig(node, "voice", "marin");
        String model = stringConfig(node, "model", null);
        String instructions = stringConfig(node, "instructions", "请以自然、适合播客主持的方式播报。");
        String playMode = stringConfig(node, "playMode", "browser_tts");
        String audioUrl = null;
        boolean realMode = openAiGateway.isConfigured();

        if (realMode) {
            OpenAiGateway.SpeechResult speechResult = openAiGateway.synthesizeSpeech(input, voice, instructions, model);
            provider = "OpenAI Audio API";
            voice = speechResult.voice();
            model = speechResult.model();
            audioUrl = speechResult.audioUrl();
            playMode = "audio_url";
        } else {
            model = model == null ? "mock-fallback" : model;
            playMode = "browser_tts";
        }

        context.state().put("audioText", input);
        context.state().put("audioUrl", audioUrl);
        return new NodeExecutionResult(
                node.id(),
                node.name(),
                node.type(),
                "SUCCESS",
                realMode ? "音频节点已通过 OpenAI 生成真实音频" : "音频节点已生成可播放语音任务（Mock 回退）",
                input,
                input,
                audioUrl,
                Map.of(
                        "provider", provider,
                        "voice", voice,
                        "model", model,
                        "instructions", instructions,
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
