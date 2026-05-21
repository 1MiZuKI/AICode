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
const debugDrawer = document.getElementById("debug-drawer");
const debugInput = document.getElementById("debug-input");
const resultSummary = document.getElementById("result-summary");
const finalScript = document.getElementById("final-script");
const nodeResults = document.getElementById("node-results");
const logResults = document.getElementById("log-results");
const audioHint = document.getElementById("audio-hint");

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

document.querySelectorAll(".node-palette").forEach((button) => {
    button.addEventListener("click", () => addNode(button.dataset.nodeType));
});

window.addEventListener("resize", renderCanvas);
window.addEventListener("pointermove", handlePointerMove);
window.addEventListener("pointerup", handlePointerUp);

async function boot() {
    try {
        const response = await fetch("/api/workflows/sample");
        state.sampleWorkflow = await response.json();
        state.workflow = cloneWorkflow(state.sampleWorkflow);
        hydrateUI();
        renderCanvas();
    } catch (error) {
        console.error(error);
        resultSummary.textContent = "样例工作流加载失败，请检查后端是否已启动。";
    }
}

function hydrateUI() {
    workflowName.textContent = state.workflow.name;
    workflowDescription.textContent = state.workflow.description;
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

    resultSummary.textContent = "工作流执行中...";
    try {
        const response = await fetch("/api/workflows/debug-run", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payload)
        });
        if (!response.ok) {
            throw new Error(`Request failed with status ${response.status}`);
        }

        state.lastRun = await response.json();
        resultSummary.textContent = `运行完成，执行了 ${state.lastRun.nodeResults.length} 个节点，模式：${state.lastRun.audioMode}`;
        finalScript.textContent = state.lastRun.audioText || state.lastRun.finalText || "没有可展示的输出。";
        audioHint.textContent = state.lastRun.audioMode === "browser_tts"
            ? "当前原型使用浏览器语音合成播放，后续可在 TTS 节点接入真实音频 URL。"
            : "当前没有可播放音频模式。";
        renderNodeResults();
        renderLogs();
    } catch (error) {
        console.error(error);
        resultSummary.textContent = "运行失败，请检查后端日志。";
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
        const box = document.createElement("div");
        box.className = "log-item";
        box.innerHTML = `
            <strong>${item.nodeName}</strong>
            <small>${new Date(item.timestamp).toLocaleTimeString()} · ${item.level}</small>
            <p>${item.message}</p>
        `;
        logResults.appendChild(box);
    });
}

function playAudio() {
    if (!state.lastRun || !state.lastRun.audioText) {
        audioHint.textContent = "请先运行工作流，拿到音频文本后再播放。";
        return;
    }
    stopAudio();
    const utterance = new SpeechSynthesisUtterance(state.lastRun.audioText);
    utterance.lang = "zh-CN";
    utterance.rate = 1.02;
    utterance.pitch = 1;
    speechSynthesis.speak(utterance);
}

function stopAudio() {
    speechSynthesis.cancel();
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
    renderCanvas();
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
