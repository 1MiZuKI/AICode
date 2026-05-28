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
public class LlmNodeExecutor implements NodeExecutor {

    private final OpenAiGateway openAiGateway;

    public LlmNodeExecutor(OpenAiGateway openAiGateway) {
        this.openAiGateway = openAiGateway;
    }

    @Override
    public NodeType supports() {
        return NodeType.LLM;
    }

    @Override
    public NodeExecutionResult execute(WorkflowNode node, String input, ExecutionContext context) {
        String persona = stringConfig(node, "persona", "AI 播客编导");
        String tone = stringConfig(node, "tone", "自然、清晰、可信");
        String configuredModel = stringConfig(node, "model", null);
        String podcastScript;
        String provider;
        String model;
        boolean realMode = openAiGateway.isConfigured();

        if (realMode) {
            OpenAiGateway.LlmResult llmResult = openAiGateway.generatePodcastScript(input, persona, tone, configuredModel);
            podcastScript = llmResult.text();
            provider = "OpenAI Responses API";
            model = llmResult.model();
        } else {
            podcastScript = """
                    这里是 %s，今天我们围绕这个主题来展开：%s。

                    先说一个核心判断，AI Agent 产品真正的门槛，并不只是把大模型接进来，而是把任务拆解、工具调用、状态传递和执行可观测性做成一个稳定闭环。

                    如果把它落到工作流层面，我们通常会先让大模型把用户意图整理成一段适合播报的内容，再交给音频工具节点进行语音合成。整个链路里最重要的是节点之间的输入输出协议一致、运行日志可追踪、失败后可以快速定位。

                    最后给一个实操建议：先从一条最短链路做起，比如“用户输入 -> LLM 节点 -> TTS 节点 -> 结束节点”，把调试面板、执行日志和结果播放都跑通，再逐步加入 RAG、人工审核和多分支路由能力。以上内容会采用%s的播客表达方式来输出。
                    """.formatted(persona, input, tone);
            provider = "Mock Spring AI Adapter";
            model = configuredModel == null ? "mock-fallback" : configuredModel;
        }

        context.state().put("llmOutput", podcastScript);
        return new NodeExecutionResult(
                node.id(),
                node.name(),
                node.type(),
                "SUCCESS",
                realMode ? "大模型节点已通过 OpenAI 生成播客串词" : "大模型节点生成了播客串词（Mock 回退）",
                podcastScript,
                null,
                null,
                Map.of(
                        "provider", provider,
                        "model", model,
                        "persona", persona,
                        "tone", tone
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
