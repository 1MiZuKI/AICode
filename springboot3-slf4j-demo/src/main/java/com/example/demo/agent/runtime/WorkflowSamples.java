package com.example.demo.agent.runtime;

import com.example.demo.agent.model.NodeType;
import com.example.demo.agent.model.WorkflowDefinition;
import com.example.demo.agent.model.WorkflowEdge;
import com.example.demo.agent.model.WorkflowNode;

import java.util.List;
import java.util.Map;

public final class WorkflowSamples {

    private WorkflowSamples() {
    }

    public static WorkflowDefinition podcastDemo() {
        return new WorkflowDefinition(
                "podcast-demo",
                "AI 播客生成工作流",
                "用户输入主题后，先由大模型生成播客串词，再调用超拟人音频合成节点，最后输出可播放结果。",
                List.of(
                        new WorkflowNode(
                                "input-1",
                                "用户输入",
                                NodeType.USER_INPUT,
                                120,
                                220,
                                Map.of(
                                        "placeholder", "输入一段主题，例如：聊聊 2026 年 AI Agent 的产品机会"
                                )
                        ),
                        new WorkflowNode(
                                "llm-1",
                                "大模型节点",
                                NodeType.LLM,
                                420,
                                200,
                                Map.of(
                                        "persona", "AI 播客编导",
                                        "tone", "专业、自然、富有节奏感",
                                        "model", "gpt-5.5"
                                )
                        ),
                        new WorkflowNode(
                                "tts-1",
                                "超拟人音频合成",
                                NodeType.TOOL_TTS,
                                760,
                                220,
                                Map.of(
                                        "provider", "OpenAI Audio API",
                                        "voice", "marin",
                                        "model", "gpt-4o-mini-tts",
                                        "instructions", "请以自然、温暖、适合播客主持的方式播报，节奏稳健。",
                                        "playMode", "audio_url"
                                )
                        ),
                        new WorkflowNode(
                                "end-1",
                                "结束节点",
                                NodeType.END,
                                1080,
                                220,
                                Map.of()
                        )
                ),
                List.of(
                        new WorkflowEdge("input-1", "llm-1"),
                        new WorkflowEdge("llm-1", "tts-1"),
                        new WorkflowEdge("tts-1", "end-1")
                )
        );
    }
}
