const state = {
    workflow: null,
    sampleWorkflow: null,
    lastRun: null,
    draggedNodeId: null,
    dragOffset: { x: 0, y: 0 }
};

const canvas = document.getElementById("canvas");
const edgeLayer = document.getElementById("edge-layer");
const workflowName = document.getElementById("workflow-name");
const workflowDescription = document.getElementById("workflow-description");
const workflowSelector = document.getElementById("workflow-selector");
const workflowTitleInput = document.getElementById("workflow-title-input");
const workflowDescriptionInput = document.getElementById("workflow-description-input");
const debugDrawer = document.getElementById("debug-drawer");
const debugInput = document.getElementById("debug-input");
const resultSummary = document.getElementById("result-summary");
const finalScript = document.getElementById("final-script");
const nodeResults = document.getElementById("node-results");
const logResults = document.getElementById("log-results");
const audioHint = document.getElementById("audio-hint");
const streamStatus = document.getElementById("stream-status");
let currentAudio = null;

document.getElementById("toggle-debug-btn").addEventListener("click", () => {
    debugDrawer.classList.toggle("closed");
});

document.getElementById("close-debug-btn").addEventListener("click", () => {
    debugDrawer.classList.add("closed");
});

document.getElementById("run-workflow-btn").addEventListener("click", runWorkflow);
document.getElementById("play-audio-btn").addEventListener("click", playAudio);
document.getElementById("stop-audio-btn").addEventListener("click", stopAudio);
document.getElementById("reset-workflow-btn").addEventListener("click", resetWorkflow);
document.getElementById("save-workflow-btn").addEventListener("click", saveWorkflow);
document.getElementById("new-workflow-btn").addEventListener("click", newWorkflow);
workflowSelector.addEventListener("change", handleWorkflowSelection);
workflowTitleInput.addEventListener("input", syncWorkflowMetaFromForm);
workflowDescriptionInput.addEventListener("input", syncWorkflowMetaFromForm);

document.querySelectorAll(".node-palette").forEach((button) => {
    button.addEventListener("click", () => addNode(button.dataset.nodeType));
});

window.addEventListener("resize", renderCanvas);
window.addEventListener("pointermove", handlePointerMove);
window.addEventListener("pointerup", handlePointerUp);

async function boot() {
    try {
        const [sampleResponse, listResponse] = await Promise.all([
            fetch("/api/workflows/sample"),
            fetch("/api/workflows")
        ]);
        state.sampleWorkflow = await sampleResponse.json();
        state.workflowSummaries = await listResponse.json();
        state.workflow = cloneWorkflow(state.sampleWorkflow);
        hydrateUI();
        renderWorkflowSelector();
        renderCanvas();
    } catch (error) {
        console.error(error);
        resultSummary.textContent = "样例工作流加载失败，请检查后端是否已启动。";
    }
}

function hydrateUI() {
    workflowName.textContent = state.workflow.name;
    workflowDescription.textContent = state.workflow.description;
    workflowTitleInput.value = state.workflow.name || "";
    workflowDescriptionInput.value = state.workflow.description || "";
    debugInput.value = "做一期 3 分钟的 AI 播客，主题是：为什么 Agent 工作流需要可视化编排与调试抽屉？";
}

function renderCanvas() {
    if (!state.workflow) {
        return;
    }

    canvas.innerHTML = "";
    state.workflow.nodes.forEach((node) => {
        const card = document.createElement("article");
        card.className = `node-card ${node.type.toLowerCase()}`;
        card.style.left = `${node.x}px`;
        card.style.top = `${node.y}px`;
        card.dataset.nodeId = node.id;
        card.innerHTML = `
            <span class="node-kind">${friendlyNodeType(node.type)}</span>
            <h3>${node.name}</h3>
            <p>${nodeDescription(node)}</p>
        `;
        enableDrag(card, node.id);
        canvas.appendChild(card);
    });

    renderEdges();
}

function renderEdges() {
    const defs = edgeLayer.querySelector("defs");
    edgeLayer.innerHTML = "";
    if (defs) {
        edgeLayer.appendChild(defs);
    }

    state.workflow.edges.forEach((edge) => {
        const sourceNode = state.workflow.nodes.find((node) => node.id === edge.source);
        const targetNode = state.workflow.nodes.find((node) => node.id === edge.target);
        if (!sourceNode || !targetNode) {
            return;
        }

        const startX = sourceNode.x + 220;
        const startY = sourceNode.y + 54;
        const endX = targetNode.x;
        const endY = targetNode.y + 54;
        const controlOffset = Math.max(60, (endX - startX) / 2);

        const path = document.createElementNS("http://www.w3.org/2000/svg", "path");
        path.setAttribute(
            "d",
            `M ${startX} ${startY} C ${startX + controlOffset} ${startY}, ${endX - controlOffset} ${endY}, ${endX} ${endY}`
        );
        edgeLayer.appendChild(path);
    });
}

function enableDrag(element, nodeId) {
    element.addEventListener("pointerdown", (event) => {
        const node = state.workflow.nodes.find((item) => item.id === nodeId);
        if (!node) {
            return;
        }
        state.draggedNodeId = nodeId;
        state.dragOffset = {
            x: event.clientX - node.x,
            y: event.clientY - node.y
        };
        element.classList.add("dragging");
    });
}

function handlePointerMove(event) {
    if (!state.draggedNodeId || !state.workflow) {
        return;
    }
    const node = state.workflow.nodes.find((item) => item.id === state.draggedNodeId);
    if (!node) {
        return;
    }
    const canvasRect = canvas.getBoundingClientRect();
    node.x = Math.max(20, event.clientX - canvasRect.left - state.dragOffset.x);
    node.y = Math.max(20, event.clientY - canvasRect.top - state.dragOffset.y);
    renderCanvas();
}

function handlePointerUp() {
    if (!state.draggedNodeId) {
        return;
    }
    state.draggedNodeId = null;
    document.querySelectorAll(".node-card.dragging").forEach((item) => {
        item.classList.remove("dragging");
    });
}

function addNode(type) {
    if (!state.workflow) {
        return;
    }
    const index = state.workflow.nodes.length + 1;
    const node = {
        id: `${type.toLowerCase()}-${Date.now()}`,
        name: defaultNodeName(type, index),
        type,
        x: 160 + ((index * 36) % 260),
        y: 420 + ((index * 28) % 140),
        config: defaultConfig(type)
    };
    state.workflow.nodes.push(node);
    renderCanvas();
}

async function runWorkflow() {
    if (!state.workflow) {
        return;
    }

    const payload = {
        workflow: state.workflow,
        inputText: debugInput.value
    };

    state.lastRun = null;
    resultSummary.textContent = "工作流执行中...";
    finalScript.textContent = "实时调试中，等待节点输出...";
    nodeResults.innerHTML = "";
    logResults.innerHTML = "";
    streamStatus.textContent = "SSE 已连接，等待执行事件...";
    try {
        const response = await fetch("/api/workflows/debug-stream", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });
        if (!response.ok || !response.body) {
            throw new Error(`Request failed with status ${response.status}`);
        }
        await consumeSseStream(response.body);
    } catch (error) {
        console.error(error);
        resultSummary.textContent = "运行失败，请检查后端日志。";
        streamStatus.textContent = "SSE 运行失败。";
    }
}

async function consumeSseStream(stream) {
    const reader = stream.getReader();
    const decoder = new TextDecoder("utf-8");
    let buffer = "";

    while (true) {
        const { value, done } = await reader.read();
        if (done) {
            streamStatus.textContent = "SSE 连接已结束。";
            break;
        }
        buffer += decoder.decode(value, { stream: true });
        const parts = buffer.split("\n\n");
        buffer = parts.pop() || "";
        parts.forEach(parseSseChunk);
    }
}

function parseSseChunk(chunk) {
    const lines = chunk.split("\n");
    let eventName = "message";
    let data = "";
    lines.forEach((line) => {
        if (line.startsWith("event:")) {
            eventName = line.slice(6).trim();
        }
        if (line.startsWith("data:")) {
            data += line.slice(5).trim();
        }
    });
    if (!data) {
        return;
    }
    const payload = JSON.parse(data);
    handleDebugEvent(eventName, payload);
}

function handleDebugEvent(eventName, payload) {
    if (eventName === "run-started") {
        resultSummary.textContent = payload.message || "工作流开始执行";
        streamStatus.textContent = `运行中：${payload.runId || "-"}`;
        return;
    }

    if (payload.logEntry) {
        prependLog(payload.logEntry);
    }

    if (eventName === "node-completed" && payload.nodeResult) {
        upsertNodeResult(payload.nodeResult);
        if (payload.nodeResult.outputText || payload.nodeResult.audioText) {
            finalScript.textContent = payload.nodeResult.outputText || payload.nodeResult.audioText;
        }
    }

    if (eventName === "run-completed" && payload.finalResult) {
        state.lastRun = payload.finalResult;
        resultSummary.textContent = `运行完成，执行了 ${state.lastRun.nodeResults.length} 个节点，模式：${state.lastRun.audioMode}`;
        finalScript.textContent = state.lastRun.audioText || state.lastRun.finalText || "没有可展示的输出。";
        audioHint.textContent = state.lastRun.audioMode === "browser_tts"
            ? "当前原型使用浏览器语音合成播放，后续可在 TTS 节点接入真实音频 URL。"
            : state.lastRun.audioMode === "audio_url"
                ? "当前已返回真实音频数据，可以直接播放。"
                : "当前没有可播放音频模式。";
        renderNodeResults();
        renderLogs();
        streamStatus.textContent = "SSE 已完成本次推送。";
    }

    if (eventName === "run-failed") {
        streamStatus.textContent = `执行失败：${payload.message || "未知错误"}`;
    }
}

function renderNodeResults() {
    nodeResults.innerHTML = "";
    state.lastRun.nodeResults.forEach((item) => {
        const box = document.createElement("div");
        box.className = "result-item";
        box.innerHTML = `
            <strong>${item.nodeName}</strong>
            <small>${friendlyNodeType(item.nodeType)} · ${item.status}</small>
            <p>${item.summary}</p>
        `;
        nodeResults.appendChild(box);
    });
}

function renderLogs() {
    logResults.innerHTML = "";
    state.lastRun.logs.forEach((item) => {
        appendLog(item);
    });
}

function appendLog(item, prepend = false) {
    const box = document.createElement("div");
    box.className = "log-item";
    box.innerHTML = `
        <strong>${item.nodeName || "workflow"}</strong>
        <small>${new Date(item.timestamp).toLocaleTimeString()} · ${item.level}</small>
        <p>${item.message}</p>
    `;
    if (prepend) {
        logResults.prepend(box);
    } else {
        logResults.appendChild(box);
    }
}

function prependLog(item) {
    appendLog(item, true);
}

function upsertNodeResult(item) {
    const existing = nodeResults.querySelector(`[data-node-result="${item.nodeId}"]`);
    if (existing) {
        existing.querySelector("small").textContent = `${friendlyNodeType(item.nodeType)} · ${item.status}`;
        existing.querySelector("p").textContent = item.summary;
        return;
    }
    const box = document.createElement("div");
    box.className = "result-item";
    box.dataset.nodeResult = item.nodeId;
    box.innerHTML = `
        <strong>${item.nodeName}</strong>
        <small>${friendlyNodeType(item.nodeType)} · ${item.status}</small>
        <p>${item.summary}</p>
    `;
    nodeResults.appendChild(box);
}

function playAudio() {
    if (!state.lastRun) {
        audioHint.textContent = "请先运行工作流，拿到音频文本后再播放。";
        return;
    }
    stopAudio();
    if (state.lastRun.audioUrl) {
        currentAudio = new Audio(state.lastRun.audioUrl);
        currentAudio.play().catch(() => {
            audioHint.textContent = "真实音频播放失败，请检查浏览器权限或音频格式。";
        });
        return;
    }
    if (!state.lastRun.audioText) {
        audioHint.textContent = "当前运行结果没有可播放音频。";
        return;
    }
    const utterance = new SpeechSynthesisUtterance(state.lastRun.audioText);
    utterance.lang = "zh-CN";
    utterance.rate = 1.02;
    utterance.pitch = 1;
    speechSynthesis.speak(utterance);
}

function stopAudio() {
    speechSynthesis.cancel();
    if (currentAudio) {
        currentAudio.pause();
        currentAudio.currentTime = 0;
        currentAudio = null;
    }
}

function resetWorkflow() {
    if (!state.sampleWorkflow) {
        return;
    }
    stopAudio();
    state.workflow = cloneWorkflow(state.sampleWorkflow);
    state.lastRun = null;
    resultSummary.textContent = "已恢复样例工作流。";
    finalScript.textContent = "等待执行结果...";
    nodeResults.innerHTML = "";
    logResults.innerHTML = "";
    streamStatus.textContent = "等待调试运行。";
    hydrateUI();
    renderCanvas();
}

async function saveWorkflow() {
    syncWorkflowMetaFromForm();
    const response = await fetch("/api/workflows", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(state.workflow)
    });
    if (!response.ok) {
        throw new Error(`Save failed with status ${response.status}`);
    }
    state.workflow = await response.json();
    resultSummary.textContent = `工作流已保存：${state.workflow.name}`;
    await refreshWorkflowList(state.workflow.id);
    hydrateUI();
}

function newWorkflow() {
    stopAudio();
    state.workflow = {
        id: "",
        name: "新的 Agent 工作流",
        description: "从这里开始设计新的节点编排。",
        nodes: cloneWorkflow(state.sampleWorkflow).nodes,
        edges: cloneWorkflow(state.sampleWorkflow).edges
    };
    state.workflow.nodes = state.workflow.nodes.map((node, index) => ({
        ...node,
        id: `${node.type.toLowerCase()}-${Date.now()}-${index}`
    }));
    state.workflow.edges = state.workflow.edges.map((edge, index) => ({
        source: state.workflow.nodes[index].id,
        target: state.workflow.nodes[index + 1].id
    })).filter((edge) => edge.source && edge.target);
    hydrateUI();
    renderCanvas();
}

async function handleWorkflowSelection() {
    if (!workflowSelector.value) {
        return;
    }
    const response = await fetch(`/api/workflows/${workflowSelector.value}`);
    if (!response.ok) {
        throw new Error(`Load failed with status ${response.status}`);
    }
    state.workflow = await response.json();
    hydrateUI();
    renderCanvas();
}

async function refreshWorkflowList(selectedId) {
    const response = await fetch("/api/workflows");
    state.workflowSummaries = await response.json();
    renderWorkflowSelector(selectedId);
}

function renderWorkflowSelector(selectedId = state.workflow?.id) {
    workflowSelector.innerHTML = "";
    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = "选择一个工作流";
    workflowSelector.appendChild(placeholder);

    (state.workflowSummaries || []).forEach((item) => {
        const option = document.createElement("option");
        option.value = item.id;
        option.textContent = `${item.name} (${item.nodeCount} 节点)`;
        if (selectedId && item.id === selectedId) {
            option.selected = true;
        }
        workflowSelector.appendChild(option);
    });
}

function syncWorkflowMetaFromForm() {
    if (!state.workflow) {
        return;
    }
    state.workflow.name = workflowTitleInput.value.trim() || "未命名工作流";
    state.workflow.description = workflowDescriptionInput.value.trim();
    workflowName.textContent = state.workflow.name;
    workflowDescription.textContent = state.workflow.description || "暂无描述";
}

function cloneWorkflow(workflow) {
    return JSON.parse(JSON.stringify(workflow));
}

function friendlyNodeType(type) {
    const names = {
        USER_INPUT: "用户输入",
        LLM: "大模型节点",
        TOOL_TTS: "音频工具节点",
        END: "结束节点"
    };
    return names[type] || type;
}

function nodeDescription(node) {
    if (node.type === "USER_INPUT") {
        return "调试抽屉输入的文本会从这里进入工作流。";
    }
    if (node.type === "LLM") {
        return "把用户主题扩写成适合播报的播客串词。";
    }
    if (node.type === "TOOL_TTS") {
        return "把串词交给语音工具，生成音频播放任务。";
    }
    return "输出最终结果并结束本次运行。";
}

function defaultNodeName(type, index) {
    if (type === "LLM") {
        return `大模型节点 ${index}`;
    }
    if (type === "TOOL_TTS") {
        return `音频工具 ${index}`;
    }
    return `结束节点 ${index}`;
}

function defaultConfig(type) {
    if (type === "LLM") {
        return {
            persona: "AI 内容策划",
            tone: "简洁、生动"
        };
    }
    if (type === "TOOL_TTS") {
        return {
            provider: "Mock Voice Studio",
            voice: "Xiaoyi Podcast Host",
            playMode: "browser_tts"
        };
    }
    return {};
}

boot();
