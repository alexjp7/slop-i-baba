// ============================================
// AI Agent Orchestration — Spring AI Alibaba
// LlmRoutingAgent + ReactAgent + SVG Graph Visualization
// ============================================

const API = '/api';
let conversationId = null;
let isProcessing = false;
let eventSource = null;

// DOM refs
const chatForm = document.getElementById('chat-form');
const messageInput = document.getElementById('message-input');
const sendBtn = document.getElementById('send-btn');
const messagesContainer = document.getElementById('messages-container');
const welcomeScreen = document.getElementById('welcome-screen');
const conversationIdEl = document.getElementById('conversation-id');
const sidebarToggle = document.getElementById('sidebar-toggle');
const sidebar = document.getElementById('sidebar');
const newChatBtn = document.getElementById('new-chat-btn');
const eventLog = document.getElementById('event-log');
const statusIndicator = document.getElementById('status-indicator');
const statusText = statusIndicator?.querySelector('.status-text');

// Agent metadata
const AGENT_ICONS = { risk: '⚡', incident: '🔥', task: '📋' };
const AGENT_LABELS = { risk: 'Risk Agent', incident: 'Incident Agent', task: 'Task Agent' };

// Tool name → SVG element ID mapping (method name from AOP → graph node id)
const TOOL_MAP = {
    'assessRiskControls':    'tool-assessRiskControls',
    'researchRisk':          'tool-researchRisk',
    'lodgeIncident':         'tool-lodgeIncident',
    'searchSimilarIncidents':  'tool-findSimilarIncidents',
    'analyzeRootCause':      'tool-analyzeRootCause',
    'createTask':            'tool-createTask',
    'assignTask':            'tool-assignTask',
    'prioritizeTask':        'tool-prioritizeTask',
};

// ============================================
// Graph State Management
// ============================================

function resetGraph() {
    // Reset all nodes
    document.querySelectorAll('.graph-node').forEach(n => {
        n.classList.remove('active', 'done', 'tool-active', 'tool-done');
    });
    // Reset all edges
    document.querySelectorAll('.graph-edge').forEach(e => {
        e.classList.remove('active', 'done');
    });
}

function activateNode(nodeId) {
    const el = document.getElementById(nodeId);
    if (el) { el.classList.remove('done', 'tool-done'); el.classList.add('active'); }
}

function completeNode(nodeId) {
    const el = document.getElementById(nodeId);
    if (el) { el.classList.remove('active'); el.classList.add('done'); }
}

function activateToolNode(toolMethodName) {
    // Deactivate previously active tools
    document.querySelectorAll('.graph-node.tool-active').forEach(n => {
        n.classList.remove('tool-active');
        n.classList.add('tool-done');
    });

    const elId = TOOL_MAP[toolMethodName];
    if (elId) {
        const el = document.getElementById(elId);
        if (el) { el.classList.remove('tool-done'); el.classList.add('tool-active'); }
    }
}

function completeAllToolsForAgent(agentName) {
    document.querySelectorAll(`.tool-node[data-agent="${agentName}"]`).forEach(n => {
        n.classList.remove('tool-active');
        n.classList.add('tool-done');
    });
}

function activateEdgesForAgent(agentName) {
    // Activate orchestrator → agent edge
    const orchEdge = document.getElementById(`edge-orch-${agentName}`);
    if (orchEdge) orchEdge.classList.add('active');

    // Activate agent → tool edges
    document.querySelectorAll(`.tool-edge[data-agent="${agentName}"]`).forEach(e => {
        e.classList.add('active');
    });

    // Activate agent → synthesizer edge
    const synthEdge = document.getElementById(`edge-${agentName}-synth`);
    if (synthEdge) synthEdge.classList.add('active');
}

function completeEdgesForAgent(agentName) {
    const orchEdge = document.getElementById(`edge-orch-${agentName}`);
    if (orchEdge) { orchEdge.classList.remove('active'); orchEdge.classList.add('done'); }

    document.querySelectorAll(`.tool-edge[data-agent="${agentName}"]`).forEach(e => {
        e.classList.remove('active'); e.classList.add('done');
    });

    const synthEdge = document.getElementById(`edge-${agentName}-synth`);
    if (synthEdge) { synthEdge.classList.remove('active'); synthEdge.classList.add('done'); }
}

// ============================================
// Chat Logic
// ============================================

chatForm.addEventListener('submit', (e) => { e.preventDefault(); sendMessage(); });

messageInput.addEventListener('input', () => {
    sendBtn.disabled = !messageInput.value.trim() || isProcessing;
    autoResize();
});

messageInput.addEventListener('keydown', (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        if (!sendBtn.disabled) sendMessage();
    }
});

document.querySelectorAll('.quick-action').forEach(btn => {
    btn.addEventListener('click', () => {
        messageInput.value = btn.dataset.message;
        sendMessage();
    });
});

newChatBtn.addEventListener('click', resetChat);
sidebarToggle?.addEventListener('click', () => sidebar.classList.toggle('open'));

function sendMessage() {
    const text = messageInput.value.trim();
    if (!text || isProcessing) return;

    if (welcomeScreen) welcomeScreen.style.display = 'none';

    appendMessage('user', text);
    messageInput.value = '';
    autoResize();
    setProcessing(true);
    resetGraph();
    clearEventLog();

    fetch(`${API}/chat/async`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ conversationId, message: text })
    })
    .then(r => r.json())
    .then(data => {
        conversationId = data.conversationId;
        conversationIdEl.textContent = conversationId.substring(0, 8) + '…';
        connectSSE(conversationId);
    })
    .catch(err => {
        console.error('Chat error:', err);
        appendMessage('assistant', 'Failed to connect to the server.', []);
        setProcessing(false);
        resetGraph();
    });
}

// ============================================
// SSE Graph Events → Light up SVG nodes
// ============================================

function connectSSE(convId) {
    if (eventSource) eventSource.close();
    eventSource = new EventSource(`${API}/graph/events/${convId}`);
    const processingEl = showProcessingIndicator();

    eventSource.addEventListener('NODE_START', (e) => {
        const event = JSON.parse(e.data);
        if (event.node === 'orchestrator') {
            activateNode('node-orchestrator');
        } else if (event.node === 'synthesizer') {
            activateNode('node-synthesizer');
        }
        addEventLogEntry('node-start', event.detail || `${event.node} started`);
        updateProcessingText(processingEl, event.detail || `Processing: ${event.node}`);
    });

    eventSource.addEventListener('NODE_COMPLETE', (e) => {
        const event = JSON.parse(e.data);
        if (event.node === 'orchestrator') {
            completeNode('node-orchestrator');
        } else if (event.node === 'synthesizer') {
            completeNode('node-synthesizer');
        }
        addEventLogEntry('node-complete', `${event.node} ✓`);
    });

    eventSource.addEventListener('ROUTING', (e) => {
        const event = JSON.parse(e.data);
        const agents = event.agentsSelected || [];
        if (agents.length > 0) {
            addEventLogEntry('routing', `Router → ${agents.join(', ')}`);
        } else {
            addEventLogEntry('routing', 'Router → direct response');
        }
        updateProcessingText(processingEl, event.detail || 'Routing complete');
    });

    eventSource.addEventListener('AGENT_START', (e) => {
        const event = JSON.parse(e.data);
        const agentName = event.currentAgent;
        // Light up the agent node
        activateNode(`node-${agentName}`);
        // Light up edges from orchestrator to this agent
        activateEdgesForAgent(agentName);
        addEventLogEntry('agent-start', `${AGENT_LABELS[agentName] || agentName} (${event.agentIndex}/${event.agentTotal})`);
        updateProcessingText(processingEl, `Running ${AGENT_LABELS[agentName] || agentName}`);
    });

    eventSource.addEventListener('AGENT_COMPLETE', (e) => {
        const event = JSON.parse(e.data);
        const agentName = event.currentAgent;
        // Mark agent done
        completeNode(`node-${agentName}`);
        completeAllToolsForAgent(agentName);
        completeEdgesForAgent(agentName);
        addEventLogEntry('agent-complete', `${AGENT_LABELS[agentName] || agentName} ✓`);
    });

    eventSource.addEventListener('TOOL_CALL', (e) => {
        const event = JSON.parse(e.data);
        // Extract method name from "🔧 ClassName.methodName"
        const detail = event.detail || '';
        const match = detail.match(/\.(\w+)$/);
        if (match) {
            activateToolNode(match[1]);
        }
        addEventLogEntry('tool-call', detail);
        updateProcessingText(processingEl, detail);
    });

    eventSource.addEventListener('COMPLETE', (e) => {
        const event = JSON.parse(e.data);
        const agents = event.agentsSelected || [];

        // Mark synthesizer done if it was activated
        completeNode('node-synthesizer');
        // Deactivate any remaining tool-active nodes
        document.querySelectorAll('.graph-node.tool-active').forEach(n => {
            n.classList.remove('tool-active');
            n.classList.add('tool-done');
        });

        addEventLogEntry('complete', 'Processing complete ✓');
        removeProcessingIndicator(processingEl);
        appendMessage('assistant', event.response, agents);
        setProcessing(false);
        eventSource.close();
        eventSource = null;
    });

    eventSource.addEventListener('ERROR', (e) => {
        const event = JSON.parse(e.data);
        addEventLogEntry('error', event.detail);
        removeProcessingIndicator(processingEl);
        appendMessage('assistant', `Error: ${event.detail}`, []);
        setProcessing(false);
        eventSource.close();
        eventSource = null;
    });

    eventSource.onerror = () => {
        if (isProcessing) {
            setTimeout(() => {
                if (isProcessing) {
                    removeProcessingIndicator(processingEl);
                    addEventLogEntry('error', 'SSE connection lost');
                    fetchFallbackResponse(convId);
                }
            }, 2000);
        }
    };
}

function fetchFallbackResponse(convId) {
    fetch(`${API}/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ conversationId: convId, message: '(reconnect)' })
    })
    .then(r => r.json())
    .then(data => {
        appendMessage('assistant', data.response, data.agentsUsed || []);
        setProcessing(false);
    })
    .catch(() => {
        appendMessage('assistant', 'Connection lost. Please try again.', []);
        setProcessing(false);
    });
}

// ============================================
// Event Log
// ============================================

function clearEventLog() {
    eventLog.innerHTML = '';
}

function addEventLogEntry(type, text) {
    const empty = eventLog.querySelector('.event-log-empty');
    if (empty) empty.remove();

    const item = document.createElement('div');
    item.className = 'event-item';
    const now = new Date();
    const timeStr = now.toLocaleTimeString('en-US', { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' });
    item.innerHTML = `
        <span class="event-dot ${type}"></span>
        <span class="event-text">${text}</span>
        <span class="event-time">${timeStr}</span>
    `;
    eventLog.appendChild(item);
    eventLog.scrollTop = eventLog.scrollHeight;
}

// ============================================
// Message Rendering
// ============================================

function appendMessage(role, text, agents = []) {
    const div = document.createElement('div');
    div.className = `message message-${role}`;

    if (role === 'assistant') {
        let badgesHtml = '';
        if (agents && agents.length > 0) {
            badgesHtml = `<div class="message-agents">${
                agents.map(a => `<span class="agent-badge ${a}">${AGENT_ICONS[a] || '⚙️'} ${a}</span>`).join('')
            }</div>`;
        }
        div.innerHTML = `<div class="message-content">${badgesHtml}${marked.parse(text || '')}</div>`;
    } else {
        div.innerHTML = `<div class="message-content">${escapeHtml(text)}</div>`;
    }
    messagesContainer.appendChild(div);
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
}

function showProcessingIndicator() {
    const div = document.createElement('div');
    div.className = 'message-processing';
    div.innerHTML = `
        <div class="processing-dots"><span></span><span></span><span></span></div>
        <span class="processing-text">LLM Router analyzing request…</span>
    `;
    messagesContainer.appendChild(div);
    messagesContainer.scrollTop = messagesContainer.scrollHeight;
    return div;
}

function updateProcessingText(el, text) {
    if (!el) return;
    const t = el.querySelector('.processing-text');
    if (t) t.textContent = text;
}

function removeProcessingIndicator(el) {
    if (el && el.parentNode) el.parentNode.removeChild(el);
}

// ============================================
// Utilities
// ============================================

function setProcessing(state) {
    isProcessing = state;
    sendBtn.disabled = state || !messageInput.value.trim();
    messageInput.disabled = state;
    if (statusIndicator) {
        if (state) {
            statusIndicator.classList.add('processing');
            if (statusText) statusText.textContent = 'Processing';
        } else {
            statusIndicator.classList.remove('processing');
            if (statusText) statusText.textContent = 'Ready';
        }
    }
    if (!state) messageInput.focus();
}

function resetChat() {
    conversationId = null;
    conversationIdEl.textContent = '';
    messagesContainer.innerHTML = '';
    if (welcomeScreen) {
        messagesContainer.appendChild(welcomeScreen);
        welcomeScreen.style.display = '';
    }
    resetGraph();
    clearEventLog();
    eventLog.innerHTML = '<div class="event-log-empty">Events will appear here during processing</div>';
    if (eventSource) { eventSource.close(); eventSource = null; }
    setProcessing(false);
}

function autoResize() {
    messageInput.style.height = 'auto';
    messageInput.style.height = Math.min(messageInput.scrollHeight, 120) + 'px';
}

function escapeHtml(text) {
    const d = document.createElement('div');
    d.textContent = text;
    return d.innerHTML;
}
