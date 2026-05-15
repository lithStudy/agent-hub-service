<template>
  <div class="agent-chat">
    <!-- 侧边栏 -->
    <div class="sidebar">
      <div class="sidebar-header">
        <span class="sidebar-title">会话历史</span>
        <button class="sidebar-refresh-btn" @click="loadSessions" :disabled="loadingSession" :title="loadingSession ? '加载中...' : '刷新'">
          🔄
        </button>
      </div>
      <div class="sessions-list">
        <div v-if="loadingSession" class="sessions-loading">加载中...</div>
        <div v-else-if="sessions.length === 0" class="sessions-empty">暂无会话</div>
        <div
          v-for="session in sessions"
          :key="session.id"
          class="session-item"
          :class="{ active: session.threadId === threadId }"
          @click="switchSession(session)"
        >
          <div class="session-title">{{ session.title || `会话 #${session.threadId.slice(-6)}` }}</div>
          <div class="session-time">{{ formatTime(session.lastActiveTime) }}</div>
        </div>
      </div>
    </div>

    <!-- 主聊天区 -->
    <div class="chat-main">
      <!-- 顶部工具栏 -->
      <div class="chat-header">
        <div class="header-left">
          <span class="header-icon">🤖</span>
          <span class="header-title">智能助手</span>
          <span class="thread-id" :title="threadId">会话 #{{ threadId.slice(0, 8) }}</span>
        </div>
        <button class="new-chat-btn" @click="newConversation" :disabled="isRunning">
          ➕ 新建对话
        </button>
      </div>

      <!-- 消息列表 -->
      <div class="messages-area" ref="messagesArea">
      <!-- PlanNotebook：根据计划类工具调用增量维护的快照 -->
      <div v-if="planNotebookPanel.show" class="plan-notebook-card">
        <div class="plan-notebook-head">
          <span class="plan-notebook-icon" aria-hidden="true">📋</span>
          <div class="plan-notebook-head-text">
            <div class="plan-notebook-kicker">执行计划</div>
            <div class="plan-notebook-title">{{ planNotebookPanel.name || '未命名计划' }}</div>
          </div>
          <button
            type="button"
            class="plan-notebook-collapse"
            @click="planNotebookPanel.metaExpanded = !planNotebookPanel.metaExpanded"
          >
            {{ planNotebookPanel.metaExpanded ? '收起说明' : '展开说明' }}
          </button>
        </div>
        <div v-show="planNotebookPanel.metaExpanded" class="plan-notebook-meta">
          <p v-if="planNotebookPanel.description" class="plan-notebook-desc">{{ planNotebookPanel.description }}</p>
          <p v-if="planNotebookPanel.expectedOutcome" class="plan-notebook-outcome">
            <span class="plan-notebook-label">预期成果</span>{{ planNotebookPanel.expectedOutcome }}
          </p>
        </div>
        <ol v-if="planNotebookPanel.subtasks.length" class="plan-notebook-steps">
          <li
            v-for="(st, idx) in planNotebookPanel.subtasks"
            :key="idx"
            class="plan-notebook-step"
            :class="'state-' + (st.state || 'todo')"
          >
            <span class="plan-step-badge">{{ subtaskStateLabel(st.state) }}</span>
            <div class="plan-step-body">
              <div class="plan-step-name">{{ st.name || '子任务 ' + (idx + 1) }}</div>
              <div v-if="st.description" class="plan-step-desc">{{ st.description }}</div>
            </div>
          </li>
        </ol>
        <p v-else class="plan-notebook-empty-steps">暂无子任务步骤</p>
      </div>

      <div v-if="displayMessages.length === 0" class="empty-state">
        <div class="empty-icon">💬</div>
        <div class="empty-text">输入消息开始与 AI 助手对话</div>
      </div>

      <div v-for="msg in displayMessages" :key="msg.id">
        <!-- 用户消息 -->
        <div v-if="msg.role === 'user'" class="message-row user">
          <div class="bubble user-bubble">{{ msg.content }}</div>
        </div>

        <!-- 助手文本消息 -->
        <div v-else-if="msg.role === 'assistant'" class="message-row assistant">
          <div class="assistant-bubble">
            <span class="bubble-avatar">🤖</span>
            <div class="bubble-body">
              <div
                v-if="msg.streaming"
                class="bubble-content bubble-content-streaming"
              >{{ msg.content }}</div>
              <div
                v-else
                class="bubble-content"
                v-html="assistantMessageHtml(msg.content)"
              ></div>
              <span v-if="msg.streaming" class="typing-cursor">▌</span>
            </div>
          </div>
        </div>

        <!-- 子 Agent 调用：专用面板，不沿用普通「工具调用」样式 -->
        <div
          v-else-if="msg.role === 'tool-call' && isSubAgentToolName(msg.toolName)"
          class="message-row assistant tool-call-msg"
        >
          <div class="subagent-call-panel">
            <div class="subagent-call-head">
              <span class="subagent-call-icon" aria-hidden="true">🧠</span>
              <div class="subagent-call-head-text">
                <div class="subagent-call-kicker">子智能体</div>
                <div class="subagent-call-title">{{ subAgentToolTitle(msg.toolName) }}</div>
              </div>
              <span v-if="msg.phase === 'done'" class="subagent-status subagent-status-done">已完成</span>
              <span v-else class="subagent-status subagent-status-run">执行中</span>
              <button
                  v-if="hasSubAgentCallDetails(msg)"
                  type="button"
                  class="subagent-call-toggle"
                  @click="msg.detailsExpanded = !msg.detailsExpanded"
              >
                <span class="tool-call-toggle-icon" :class="{ open: msg.detailsExpanded }">▸</span>
                {{ msg.detailsExpanded ? '收起详情' : '展开详情' }}
              </button>
            </div>
            <p v-if="subAgentTaskLine(msg)" class="subagent-call-task">{{ subAgentTaskLine(msg) }}</p>
            <div
              v-if="latestProgress(msg)"
              class="subagent-progress-inline"
              :title="latestProgress(msg)"
            >
              <span class="subagent-progress-dot"></span>
              <span class="subagent-progress-text">{{ latestProgress(msg) }}</span>

            </div>

            <div v-show="msg.detailsExpanded" class="subagent-call-body">
              <div v-if="msg.progressList && msg.progressList.length" class="subagent-call-block">
                <div class="subagent-call-block-title">阶段记录</div>
                <ol class="subagent-progress-list">
                  <li v-for="(stage, idx) in msg.progressList" :key="idx">{{ stage }}</li>
                </ol>
              </div>
              <div v-if="subAgentRawArgsLine(msg)" class="subagent-call-block">
                <div class="subagent-call-block-title">调用参数（技术视图）</div>
                <pre class="subagent-call-code">{{ subAgentRawArgsLine(msg) }}</pre>
              </div>
              <div v-if="msg.phase === 'done' && toolResultLine(msg)" class="subagent-call-block">
                <div class="subagent-call-block-title">返回内容（技术视图）</div>
                <pre class="subagent-call-code">{{ toolResultLine(msg) }}</pre>
              </div>
            </div>
          </div>
        </div>
        <div
          v-if="msg.role === 'tool-call' && isSubAgentToolName(msg.toolName) && toolBypassMarkdown(msg)"
          class="message-row assistant"
        >
          <div class="tool-bypass-markdown-card">
            <div class="tool-bypass-markdown-title">子智能体结果</div>
            <div class="tool-bypass-markdown-content" v-html="assistantMessageHtml(toolBypassMarkdown(msg))"></div>
          </div>
        </div>

        <!-- 普通工具调用追踪（含 HITL：参数与结果摘要；交互见下方专用卡片） -->
        <div v-else-if="msg.role === 'tool-call'" class="message-row assistant tool-call-msg">
          <div class="tool-call-panel" :class="{ 'tool-call-panel-hitl': isHitlToolName(msg.toolName) }">
            <div class="tool-call-title-row">
              <span class="tool-call-wrench" aria-hidden="true">🔧</span>
              <span class="tool-call-heading">工具调用</span>
              <code class="tool-call-fn">{{ msg.toolName }}</code>
              <span v-if="isHitlToolName(msg.toolName)" class="tool-badge-hitl">人机交互</span>
              <span v-if="msg.phase === 'done'" class="tool-status tool-status-ok">已完成</span>
              <span v-else class="tool-status tool-status-run">执行中</span>
              <button
                  v-if="hasToolCallDetails(msg)"
                  type="button"
                  class="tool-call-toggle"
                  @click="msg.detailsExpanded = !msg.detailsExpanded"
              >
                <span class="tool-call-toggle-icon" :class="{ open: msg.detailsExpanded }">▸</span>
                {{ msg.detailsExpanded ? '收起详情' : '展开详情' }}
              </button>
            </div>

            <div v-show="msg.detailsExpanded" class="tool-call-body">
              <div v-if="toolArgsLine(msg)" class="tool-call-block">
                <div class="tool-call-block-title">参数</div>
                <pre class="tool-call-code">{{ toolArgsLine(msg) }}</pre>
              </div>
              <div v-if="msg.phase === 'done' && toolResultLine(msg)" class="tool-call-block">
                <div class="tool-call-block-title">返回</div>
                <pre class="tool-call-code">{{ toolResultLine(msg) }}</pre>
              </div>
            </div>
          </div>
        </div>

        <!-- HITL 工具调用卡片 -->
        <div v-else-if="msg.role === 'hitl'" class="message-row hitl">
          <AskUserCard
            v-if="msg.toolName === 'ask_user'"
            :tool-call-id="msg.toolCallId"
            :args="msg.args"
            :answered="msg.answered"
            :answer="msg.answer"
            :auto-dismissed="msg.autoDismissed"
            @submit="onHitlSubmit"
          />
          <ApproveActionCard
            v-else-if="msg.toolName === 'approve_action'"
            :tool-call-id="msg.toolCallId"
            :args="msg.args"
            :answered="msg.answered"
            :answer="msg.answer"
            :auto-dismissed="msg.autoDismissed"
            @submit="onHitlSubmit"
          />
          <ClarifyRequirementCard
            v-else-if="msg.toolName === 'clarify_requirement'"
            :tool-call-id="msg.toolCallId"
            :args="msg.args"
            :answered="msg.answered"
            :answer="msg.answer"
            :auto-dismissed="msg.autoDismissed"
            @submit="onHitlSubmit"
          />
          <GenericHitlFallbackCard
            v-else
            :tool-call-id="msg.toolCallId"
            :tool-name="msg.toolName"
            :args="msg.args"
            :answered="msg.answered"
            :answer="msg.answer"
            :auto-dismissed="msg.autoDismissed"
            @submit="onHitlSubmit"
          />
        </div>

        <!-- 工具结果（用户已回复）气泡 -->
        <div v-else-if="msg.role === 'tool-answer'" class="message-row user">
          <div class="bubble user-bubble tool-answer-bubble">
            <span class="tool-answer-label">已回复</span>
            {{ msg.displayContent }}
          </div>
        </div>
      </div>

      <!-- 加载中 -->
      <div v-if="isRunning && !hasStreamingMsg && !hasActiveToolCall" class="message-row assistant">
        <div class="assistant-bubble">
          <span class="bubble-avatar">🤖</span>
          <div class="bubble-body">
            <span class="typing-dots"><span></span><span></span><span></span></span>
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区 -->
    <div class="input-area">
      <div v-if="errorMsg" class="error-bar">
        ⚠️ {{ errorMsg }}
        <button @click="errorMsg = ''" class="error-close">✕</button>
      </div>
      <div class="input-row">
        <textarea
          ref="inputRef"
          v-model="inputText"
          class="chat-input"
          placeholder="输入消息，Enter 发送（Shift+Enter 换行）"
          rows="1"
          :disabled="isRunning || hasPendingHitl"
          @keydown.enter.exact.prevent="sendMessage"
          @input="autoResize"
        ></textarea>
        <button
          class="send-btn"
          :disabled="!inputText.trim() || isRunning || hasPendingHitl"
          @click="sendMessage"
        >
          <span v-if="isRunning">⏳</span>
          <span v-else>发送</span>
        </button>
      </div>
      <div v-if="hasPendingHitl" class="hitl-hint">
        ⏸ 等待你回复上方的交互请求后，助手将继续运行
      </div>
    </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onBeforeUnmount, onMounted, onUnmounted, defineComponent, watch, onErrorCaptured, getCurrentInstance } from 'vue'
import { createAgent } from '../api/agui.js'
import MarkdownIt from 'markdown-it'

// #region agent log
function dbgLog(location, message, data) {
  try {
    fetch('http://127.0.0.1:7583/ingest/a5b7dbda-7ef3-4ee4-83a0-8cb5dce54dee', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'X-Debug-Session-Id': '541b73' },
      body: JSON.stringify({
        sessionId: '541b73',
        location,
        message,
        data,
        timestamp: Date.now()
      })
    }).catch(() => {})
  } catch (_) { /* noop */ }
}
// #endregion

// ─── 工具函数 ──────────────────────────────────────────────────────────────────
const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
  typographer: true
})

// 防止 markdown 链接注入 javascript: / data: 等协议
const defaultValidateLink = md.validateLink?.bind(md)
md.validateLink = (url) => {
  const u = String(url || '').trim().toLowerCase()
  if (u.startsWith('javascript:') || u.startsWith('data:') || u.startsWith('vbscript:')) return false
  return defaultValidateLink ? defaultValidateLink(url) : true
}

function assistantMessageHtml(text) {
  if (text == null || text === '') return ''
  return md.render(String(text))
}

const HITL_TOOLS = new Set(['ask_user', 'approve_action', 'clarify_requirement'])

function isHitlToolName(name) {
  return name != null && HITL_TOOLS.has(name)
}

/** 保证每个 toolCallId 都有一条追踪行（兼容未发 START、仅 ARGS/END 的工具） */
function autoDismissUnansweredHitl(toolCallId) {
  const hitlRow = displayMessages.find(m => m.role === 'hitl' && m.toolCallId === toolCallId && !m.answered)
  if (!hitlRow) return
  hitlRow.answered = true
  hitlRow.autoDismissed = true
  hitlRow.answer = null
  // #region agent log
  dbgLog('AgentChat.vue:autoDismissUnansweredHitl', 'HITL auto-dismissed on TOOL_CALL_RESULT', {
    hypothesisId: 'H18',
    toolCallId,
    hitlId: hitlRow.id,
    toolName: hitlRow.toolName
  })
  // #endregion
}

function ensureToolCallRow(toolCallId, toolName) {
  let row = displayMessages.find(m => m.role === 'tool-call' && m.toolCallId === toolCallId)
  if (row) {
    if (toolName && (!row.toolName || row.toolName === '(unknown)')) row.toolName = toolName
    if (row.detailsExpanded === undefined) row.detailsExpanded = false
    if (!Array.isArray(row.progressList)) row.progressList = []
    if (typeof row.toolBypassContent !== 'string') row.toolBypassContent = ''
    return row
  }
  row = reactive({
    id: `tool-call-${toolCallId}`,
    role: 'tool-call',
    toolCallId,
    toolName: toolName || '(unknown)',
    argsRaw: '',
    args: null,
    phase: 'started',
    result: null,
    detailsExpanded: false,
    progressList: [],
    toolBypassContent: ''
  })
  displayMessages.push(row)
  return row
}

/**
 * 子 Agent 工具名白名单（与主 Agent Toolkit 注册名一致）。
 * 新增子 Agent 时：扩展本 Set，并在 SUB_AGENT_TITLE_MAP 补充界面标题。
 */

function isSubAgentToolName(name) {
  return name != null &&  name.startsWith('agent_')

}

/** AgentScope PlanNotebook 注册的工具名（与 PlanNotebook.java 一致） */
const PLAN_NOTEBOOK_TOOL_NAMES = new Set([
  'create_plan',
  'update_plan_info',
  'revise_current_plan',
  'update_subtask_state',
  'finish_subtask',
  'view_subtasks',
  'get_subtask_count',
  'finish_plan',
  'view_historical_plans',
  'recover_historical_plan'
])

function isPlanNotebookToolName(name) {
  return name != null && PLAN_NOTEBOOK_TOOL_NAMES.has(name)
}

const planNotebookPanel = reactive({
  show: false,
  name: '',
  description: '',
  expectedOutcome: '',
  metaExpanded: true,
  subtasks: []
})

function resetPlanNotebookPanel() {
  planNotebookPanel.show = false
  planNotebookPanel.name = ''
  planNotebookPanel.description = ''
  planNotebookPanel.expectedOutcome = ''
  planNotebookPanel.metaExpanded = true
  planNotebookPanel.subtasks.splice(0)
}

function normalizePlanSubtaskState(raw) {
  if (raw == null) return 'todo'
  const s = String(raw).toLowerCase().replace(/-/g, '_')
  if (s === 'in_progress' || s === 'todo' || s === 'done' || s === 'abandoned') return s
  return 'todo'
}

function subtaskStateLabel(state) {
  const s = normalizePlanSubtaskState(state)
  if (s === 'done') return '完成'
  if (s === 'in_progress') return '进行中'
  if (s === 'abandoned') return '已放弃'
  return '待办'
}

function planSnapshotFromCreateArgs(args) {
  if (!args || typeof args !== 'object') return null
  const name = args.name != null ? String(args.name) : ''
  const description = args.description != null ? String(args.description) : ''
  const expectedOutcome = args.expected_outcome != null ? String(args.expected_outcome) : ''
  const rawList = args.subtasks
  const subtasks = []
  if (Array.isArray(rawList)) {
    for (const m of rawList) {
      if (!m || typeof m !== 'object') continue
      subtasks.push({
        name: m.name != null ? String(m.name) : '',
        description: m.description != null ? String(m.description) : '',
        expectedOutcome: m.expected_outcome != null ? String(m.expected_outcome) : '',
        state: 'todo'
      })
    }
  }
  return { name, description, expectedOutcome, subtasks }
}

function mapToPlanSubtask(m) {
  if (!m || typeof m !== 'object') return null
  return {
    name: m.name != null ? String(m.name) : '',
    description: m.description != null ? String(m.description) : '',
    expectedOutcome: m.expected_outcome != null ? String(m.expected_outcome) : '',
    state: normalizePlanSubtaskState(m.state)
  }
}

function isPlanCreateFailureResult(text) {
  if (text == null || text === '') return false
  const t = String(text).toLowerCase()
  return t.includes('cannot create plan') || t.includes('exceeds the maximum')
}

function applyPlanNotebookTool(toolName, args, resultText) {
  if (!isPlanNotebookToolName(toolName)) return

  if (toolName === 'create_plan') {
    console.log("create_plan:"+JSON.stringify(args))
    const snap = planSnapshotFromCreateArgs(args)
    if (snap && (snap.name || snap.subtasks.length)) {
      planNotebookPanel.show = true
      planNotebookPanel.name = snap.name
      planNotebookPanel.description = snap.description
      planNotebookPanel.expectedOutcome = snap.expectedOutcome
      // 用新建计划的子任务快照替换 planNotebookPanel.subtasks
      planNotebookPanel.subtasks.splice(0, planNotebookPanel.subtasks.length, ...snap.subtasks)

      planNotebookPanel.metaExpanded = true
    }
    console.log("create_plan planNotebookPanel:"+JSON.stringify(planNotebookPanel))
    if (resultText != null && isPlanCreateFailureResult(resultText)) {
      resetPlanNotebookPanel()
    }
    return
  }

  if (!planNotebookPanel.show && toolName !== 'finish_plan') return

  if (toolName === 'update_plan_info') {
    if (!args || typeof args !== 'object') return
    if (args.name != null && String(args.name).trim() !== '') planNotebookPanel.name = String(args.name).trim()
    if (args.description != null && String(args.description).trim() !== '') {
      planNotebookPanel.description = String(args.description).trim()
    }
    if (args.expected_outcome != null && String(args.expected_outcome).trim() !== '') {
      planNotebookPanel.expectedOutcome = String(args.expected_outcome).trim()
    }
    return
  }

  if (toolName === 'revise_current_plan') {
    if (!args || typeof args !== 'object') return
    const idx = Number(args.subtask_idx)
    const action = args.action != null ? String(args.action).toLowerCase() : ''
    const list = planNotebookPanel.subtasks
    if (!Number.isInteger(idx) || idx < 0) return
    if (action === 'delete') {
      if (idx < list.length) list.splice(idx, 1)
      return
    }
    const sub = mapToPlanSubtask(args.subtask)
    if (action === 'add') {
      const row = sub || { name: '', description: '', expectedOutcome: '', state: 'todo' }
      if (idx > list.length) return
      list.splice(idx, 0, row)
      return
    }
    if (action === 'revise') {
      if (sub && idx < list.length) list.splice(idx, 1, sub)
    }
    return
  }

  if (toolName === 'update_subtask_state') {
    if (!args || typeof args !== 'object') return
    const idx = Number(args.subtask_idx)
    const list = planNotebookPanel.subtasks
    if (!Number.isInteger(idx) || idx < 0 || idx >= list.length) return
    list[idx].state = normalizePlanSubtaskState(args.state)
    return
  }

  if (toolName === 'finish_subtask') {
    if (!args || typeof args !== 'object') return
    const idx = Number(args.subtask_idx)
    const list = planNotebookPanel.subtasks
    if (!Number.isInteger(idx) || idx < 0 || idx >= list.length) return
    list[idx].state = 'done'
    if (idx + 1 < list.length) {
      const next = list[idx + 1]
      if (normalizePlanSubtaskState(next.state) === 'todo') next.state = 'in_progress'
    }
    return
  }

  if (toolName === 'finish_plan') {
    if (resultText == null) return
    const t = String(resultText).toLowerCase()
    if (t.includes('finished successfully')) {
      resetPlanNotebookPanel()
    }
  }
}

function replayPlanNotebookFromHistory(rows) {
  resetPlanNotebookPanel()
  for (const m of rows) {
    if (m.role !== 'tool-call') continue
    applyPlanNotebookTool(m.toolName, m.args, m.result)
  }
}

/** 子 Agent 注册名 → 界面主标题（不展示内部 tool 名） */
const SUB_AGENT_TITLE_MAP = {
  agent_generate_health_plan: '健康管理方案生成',
  agent_generate_follow_up: '随访计划生成'
}

function subAgentToolTitle(toolName) {
  if (toolName != null && SUB_AGENT_TITLE_MAP[toolName]) {
    return SUB_AGENT_TITLE_MAP[toolName]
  }
  return '子任务处理中'
}

/** 主 Agent 传入子调用的说明文案（如 message），用于主区域展示 */
function subAgentTaskLine(msg) {
  if (!msg) return ''
  const fromArgs = msg.args && typeof msg.args === 'object' ? msg.args.message : null
  if (fromArgs != null && String(fromArgs).trim() !== '') {
    return String(fromArgs).trim()
  }
  const raw = (msg.argsRaw || '').trim()
  if (!raw) return ''
  try {
    const o = JSON.parse(raw)
    if (o && typeof o.message === 'string' && o.message.trim() !== '') {
      return o.message.trim()
    }
  } catch {
    /* 非 JSON 则不在主区展示原始串 */
  }
  return ''
}

function subAgentRawArgsLine(msg) {
  return toolArgsLine(msg) || ''
}

function hasSubAgentCallDetails(msg) {
  const hasProgress = Array.isArray(msg.progressList) && msg.progressList.length > 0
  const hasRawArgs = Boolean(subAgentRawArgsLine(msg))
  const hasRes = msg.phase === 'done' && Boolean(toolResultLine(msg))
  return Boolean(hasProgress || hasRawArgs || hasRes)
}

function latestSubAgentProgressRow() {
  for (let i = displayMessages.length - 1; i >= 0; i--) {
    const m = displayMessages[i]
    if (m.role === 'tool-call' && m.phase !== 'done' && isSubAgentToolName(m.toolName)) {
      return m
    }
  }
  return null
}

function pushSubAgentProgress(row, stage) {
  if (!row || !stage) return
  if (!Array.isArray(row.progressList)) row.progressList = []
  const last = row.progressList[row.progressList.length - 1]
  if (last === stage) return
  row.progressList.push(stage)
}

function toolArgsLine(msg) {
  if (msg.args != null && typeof msg.args === 'object') {
    return JSON.stringify(msg.args, null, 2)
  }
  const raw = (msg.argsRaw || '').trim()
  return raw
}

function toolResultLine(msg) {
  const c = msg.result
  if (c == null || c === '') return ''
  const s = typeof c === 'string' ? c : JSON.stringify(c)
  try {
    let p = JSON.parse(s)
    if (typeof p === 'string') {
      try {
        p = JSON.parse(p)
      } catch {
        /* 保持为字符串 */
      }
    }
    return typeof p === 'object' && p !== null ? JSON.stringify(p, null, 2) : String(p)
  } catch {
    return s
  }
}

/** 是否存在可展示的参数、返回（用于展开条）；子 Agent 见 hasSubAgentCallDetails */
function hasToolCallDetails(msg) {
  return Boolean(toolArgsLine(msg) || (msg.phase === 'done' && toolResultLine(msg)))
}

function latestProgress(msg) {
  if (!msg || !Array.isArray(msg.progressList) || !msg.progressList.length) return ''
  return msg.progressList[msg.progressList.length - 1]
}

function toolBypassMarkdown(msg) {
  if (!msg || typeof msg.toolBypassContent !== 'string') return ''
  return msg.toolBypassContent.trim()
}

function appendToolBypassResult(toolName, resultText) {
  if (!toolName || typeof resultText !== 'string' || resultText.trim() === '') return
  for (let i = displayMessages.length - 1; i >= 0; i--) {
    const row = displayMessages[i]
    if (row.role !== 'tool-call') continue
    if (row.toolName !== toolName) continue
    const incoming = resultText.trim()
    const oldVal = typeof row.toolBypassContent === 'string' ? row.toolBypassContent.trim() : ''
    if (oldVal === incoming) return
    row.toolBypassContent = oldVal ? `${oldVal}\n\n---\n\n${incoming}` : incoming
    return
  }
}

// ─── 展示状态 ──────────────────────────────────────────────────────────────────
const threadId = ref('')
const displayMessages = reactive([])
const inputText = ref('')
const isRunning = ref(false)
const errorMsg = ref('')
const messagesArea = ref(null)
const inputRef = ref(null)
const sessions = reactive([])
const loadingSession = ref(false)
const userId = 'user_00001' // 先写死
const isFirstMessage = ref(true) // 标记是否是第一条消息

// ─── 计算 ───────────────────────────────────────────────────────────────────────
const hasStreamingMsg = computed(() => displayMessages.some(m => m.role === 'assistant' && m.streaming))
const hasActiveToolCall = computed(() =>
  displayMessages.some(m => m.role === 'tool-call' && m.phase !== 'done'))
const hasPendingHitl = computed(() => displayMessages.some(m => m.role === 'hitl' && !m.answered))

// #region agent log
watch(
  () => displayMessages.length,
  (newLen, oldLen) => {
    const hitlRows = displayMessages.filter(m => m.role === 'hitl').length
    dbgLog('AgentChat.vue:watchDisplayMessages', 'displayMessages length changed', {
      hypothesisId: 'H2',
      oldLen,
      newLen,
      hitlRows,
      snapshot: displayMessages.map(m => ({ id: m.id, role: m.role, toolName: m.toolName, phase: m.phase, answered: m.answered }))
    })
  }
)

onErrorCaptured((err, instance, info) => {
  dbgLog('AgentChat.vue:onErrorCaptured', 'Vue error captured', {
    hypothesisId: 'H6,H8',
    errName: err?.name,
    errMessage: err?.message,
    errStack: String(err?.stack || '').slice(0, 800),
    info,
    componentName: instance?.type?.name || instance?.type?.__name || 'unknown'
  })
  return true
})

const __rootInst = getCurrentInstance()
if (__rootInst && __rootInst.appContext && __rootInst.appContext.config) {
  const prevHandler = __rootInst.appContext.config.errorHandler
  __rootInst.appContext.config.errorHandler = (err, instance, info) => {
    dbgLog('AgentChat.vue:app.errorHandler', 'App-level error', {
      hypothesisId: 'H6,H8',
      errName: err?.name,
      errMessage: err?.message,
      errStack: String(err?.stack || '').slice(0, 800),
      info,
      componentName: instance?.type?.name || instance?.type?.__name || 'unknown'
    })
    if (typeof prevHandler === 'function') prevHandler(err, instance, info)
  }
  const prevWarnHandler = __rootInst.appContext.config.warnHandler
  __rootInst.appContext.config.warnHandler = (msg, instance, trace) => {
    dbgLog('AgentChat.vue:app.warnHandler', 'Vue warning', {
      hypothesisId: 'H13,H14',
      msg: String(msg).slice(0, 400),
      componentName: instance?.type?.name || instance?.type?.__name || 'unknown',
      trace: String(trace || '').slice(0, 400)
    })
    if (typeof prevWarnHandler === 'function') prevWarnHandler(msg, instance, trace)
  }
}

// Intercept console.warn/error globally to capture Vue template compiler failures
if (typeof window !== 'undefined' && !window.__dbgConsoleHooked) {
  window.__dbgConsoleHooked = true
  const origWarn = console.warn
  const origError = console.error
  console.warn = function (...args) {
    try {
      const text = args.map(a => (typeof a === 'string' ? a : (a && a.message) || String(a))).join(' ')
      if (text.includes('Vue') || text.includes('template') || text.includes('render') || text.includes('[Vue')) {
        dbgLog('AgentChat.vue:console.warn', 'console.warn', { hypothesisId: 'H13,H14', text: text.slice(0, 500) })
      }
    } catch (_) { /* noop */ }
    return origWarn.apply(this, args)
  }
  console.error = function (...args) {
    try {
      const text = args.map(a => (typeof a === 'string' ? a : (a && a.message) || String(a))).join(' ')
      dbgLog('AgentChat.vue:console.error', 'console.error', { hypothesisId: 'H13,H14', text: text.slice(0, 500) })
    } catch (_) { /* noop */ }
    return origError.apply(this, args)
  }
}
// #endregion

// ─── 工具 ───────────────────────────────────────────────────────────────────────
function scrollToBottom() {
  nextTick(() => {
    if (messagesArea.value) messagesArea.value.scrollTop = messagesArea.value.scrollHeight
  })
}
function autoResize() {
  if (!inputRef.value) return
  inputRef.value.style.height = 'auto'
  inputRef.value.style.height = Math.min(inputRef.value.scrollHeight, 160) + 'px'
}

/**
 * 格式化时间显示
 */
function formatTime(timeStr) {
  if (!timeStr) return ''
  const date = new Date(timeStr)
  const now = new Date()
  const diffMs = now - date
  const diffMins = Math.floor(diffMs / 60000)
  const diffHours = Math.floor(diffMs / 3600000)
  const diffDays = Math.floor(diffMs / 86400000)

  if (diffMins < 1) return '刚刚'
  if (diffMins < 60) return `${diffMins}分钟前`
  if (diffHours < 24) return `${diffHours}小时前`
  if (diffDays < 7) return `${diffDays}天前`

  return date.toLocaleDateString('zh-CN')
}

/**
 * 加载会话列表
 */
async function loadSessions() {
  loadingSession.value = true
  try {
    const response = await fetch(`${import.meta.env.VITE_AGUI_BASE_URL || ''}/ai/agui/sessions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ pageNumber: 1, pageSize: 10, userId })
    })
    const result = await response.json()
    if (result.code === '200' && result.data?.results) {
      sessions.splice(0, sessions.length, ...result.data.results)
    }
  } catch (err) {
    console.error('Failed to load sessions:', err)
  } finally {
    loadingSession.value = false
  }
}

/**
 * 从 detail API 返回的消息格式转换为 displayMessages 格式
 */
function convertDetailMessagesToDisplay(detailMessages) {
  const converted = []

  for (const msg of detailMessages) {
    const role = msg.role?.toLowerCase() || 'user'

    if (role === 'user') {
      // 用户消息
      const textContent = msg.messages?.content?.find(c => c.type === 'text')?.text || ''
      converted.push(reactive({
        id: msg.id,
        role: 'user',
        content: textContent
      }))
    } else if (role === 'assistant') {
      // 助手消息 - 可能包含文本和工具调用
      const textContent = msg.messages?.content?.find(c => c.type === 'text')?.text || ''
      if (textContent) {
        converted.push(reactive({
          id: msg.id,
          role: 'assistant',
          content: textContent,
          streaming: false
        }))
      }

      // 处理工具调用
      const toolUses = msg.messages?.content?.filter(c => c.type === 'tool_use') || []
      for (const toolUse of toolUses) {
        const toolCallId = toolUse.id
        const toolName = toolUse.name
        const toolInput = toolUse.input || {}

        converted.push(reactive({
          id: `tool-call-${toolCallId}`,
          role: 'tool-call',
          toolCallId,
          toolName,
          args: toolInput,
          argsRaw: JSON.stringify(toolInput),
          phase: 'done',
          result: null,
          detailsExpanded: false
        }))
      }
    } else if (role === 'tool') {
      // 工具结果消息
      const toolResult = msg.messages?.content?.find(c => c.type === 'tool_result')
      if (toolResult) {
        const toolCallId = toolResult.id
        const output = toolResult.output?.[0]?.text || JSON.stringify(toolResult.output)

        // 更新对应的工具调用行的结果
        const toolCallRow = converted.find(m => m.role === 'tool-call' && m.toolCallId === toolCallId)
        if (toolCallRow) {
          toolCallRow.result = output
          toolCallRow.phase = 'done'

          // 只有当是人机交互工具时，才显示工具答案气泡
          if (isHitlToolName(toolCallRow.toolName)) {
            converted.push(reactive({
              id: msg.id,
              role: 'tool-answer',
              displayContent: typeof output === 'string' ? output : JSON.stringify(output)
            }))
          }
        }
      }
    }
  }

  replayPlanNotebookFromHistory(converted)
  return converted
}

/**
 * 加载会话详情
 */
async function loadSessionDetail(session) {
  try {
    const response = await fetch(`${import.meta.env.VITE_AGUI_BASE_URL || ''}/ai/agui/detail`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId, threadId: session.threadId })
    })
    const result = await response.json()
    if (result.code === '200' && Array.isArray(result.data)) {
      const converted = convertDetailMessagesToDisplay(result.data)
      displayMessages.splice(0, displayMessages.length, ...converted)
      scrollToBottom()
    }
  } catch (err) {
    console.error('Failed to load session detail:', err)
    errorMsg.value = '加载会话详情失败'
  }
}

/**
 * 切换到指定会话
 */
function switchSession(session) {
  if (session.threadId === threadId.value) return
  agent?.abortRun()
  displayMessages.splice(0)
  resetPlanNotebookPanel()
  inputText.value = ''
  errorMsg.value = ''
  isRunning.value = false
  isFirstMessage.value = true // 重置第一条消息标记
  threadId.value = session.threadId
  // 创建新 agent 实例并设置 threadId
  agent = createAgent()
  agent.threadId = session.threadId
  agent.subscribe({
    onTextMessageStartEvent({ event }) {
      displayMessages.push(reactive({ id: event.messageId, role: 'assistant', content: '', streaming: true }))
      scrollToBottom()
    },
    onTextMessageContentEvent({ event, textMessageBuffer }) {
      const bubble = displayMessages.find(m => m.id === event.messageId && m.role === 'assistant')
      if (bubble) { bubble.content = textMessageBuffer; scrollToBottom() }
    },
    onTextMessageEndEvent({ event, textMessageBuffer }) {
      const bubble = displayMessages.find(m => m.id === event.messageId && m.role === 'assistant')
      if (bubble) {
        if (textMessageBuffer != null && textMessageBuffer !== '') bubble.content = textMessageBuffer
        bubble.streaming = false
        scrollToBottom()
      }
    },
    onToolCallStartEvent({ event }) {
      ensureToolCallRow(event.toolCallId, event.toolCallName)
      scrollToBottom()
    },
    onToolCallArgsEvent({ event, toolCallBuffer, toolCallName }) {
      const row = ensureToolCallRow(event.toolCallId, toolCallName)
      row.argsRaw = toolCallBuffer || ''
      scrollToBottom()
    },
    onToolCallEndEvent({ event, toolCallName, toolCallArgs }) {
      const row = ensureToolCallRow(event.toolCallId, toolCallName)
      row.args = toolCallArgs ?? null
      row.phase = 'await_result'
      applyPlanNotebookTool(toolCallName, toolCallArgs, null)
      if (HITL_TOOLS.has(toolCallName)) {
        displayMessages.push(reactive({
          id: crypto.randomUUID(), role: 'hitl',
          toolCallId: event.toolCallId, toolName: toolCallName,
          args: toolCallArgs, answered: false, answer: null
        }))
      }
      scrollToBottom()
    },
    onToolCallResultEvent({ event }) {
      const row = ensureToolCallRow(event.toolCallId, null)
      row.result = event.content
      row.phase = 'done'
      applyPlanNotebookTool(row.toolName, row.args, event.content)
      autoDismissUnansweredHitl(event.toolCallId)
      scrollToBottom()
    },
    onRunErrorEvent({ event }) { errorMsg.value = (event && event.message) || 'Agent 运行出错' },
    onRawEvent({ event }) {
      const raw = event && event.rawEvent
      if (raw == null || typeof raw !== 'object') return
      if (raw.type === 'subagent_tool_result' && typeof raw.tool === 'string' && typeof raw.result === 'string') {
        appendToolBypassResult(raw.tool, raw.result)
        scrollToBottom()
        return
      }
      const err =
        typeof raw.error === 'string'
          ? raw.error
          : raw.error != null &&
              typeof raw.error === 'object' &&
              typeof raw.error.message === 'string'
            ? raw.error.message
            : typeof raw.message === 'string'
              ? raw.message
              : null
      if (err && String(err).trim()) errorMsg.value = String(err).trim()
    },
    onRunFailed({ error }) {
      if (error?.name !== 'AbortError') errorMsg.value = error?.message || '请求失败，请稍后重试'
    }
  })

  // 加载会话详情
  loadSessionDetail(session)
}

/**
 * HttpAgent 在多条 TOOL_CALL 未带 parentMessageId 时，会为每条工具各建一条仅含 toolCalls 的 assistant，
 * 形成「assistant + assistant」而中间没有 tool，违反 OpenAI/DashScope 协议。
 * 同时在同一 assistant 下多条 tool 的返回顺序可能与 tool_calls 顺序不一致，也需对齐。
 */
function isToolOnlyAssistant(msg) {
  return (
    msg &&
    msg.role === 'assistant' &&
    Array.isArray(msg.toolCalls) &&
    msg.toolCalls.length > 0 &&
    (msg.content == null || String(msg.content).trim() === '')
  )
}

function mergeConsecutiveToolOnlyAssistants(messages) {
  let i = 0
  while (i < messages.length - 1) {
    const a = messages[i]
    const b = messages[i + 1]
    if (isToolOnlyAssistant(a) && isToolOnlyAssistant(b)) {
      a.toolCalls = [...a.toolCalls, ...b.toolCalls]
      messages.splice(i + 1, 1)
      continue
    }
    i++
  }
}

function reorderToolMessagesAfterAssistant(messages) {
  for (let i = 0; i < messages.length; i++) {
    const m = messages[i]
    if (m?.role !== 'assistant' || !m.toolCalls?.length) continue
    const orderIds = m.toolCalls.map(tc => tc.id).filter(Boolean)
    if (orderIds.length <= 1) continue
    let end = i + 1
    while (end < messages.length && messages[end]?.role === 'tool') end++
    const blockLen = end - (i + 1)
    if (blockLen <= 1) continue
    const tools = messages.slice(i + 1, end)
    const byId = new Map(tools.map(t => [t.toolCallId, t]))
    const sorted = []
    for (const id of orderIds) {
      const t = byId.get(id)
      if (t) {
        sorted.push(t)
        byId.delete(id)
      }
    }
    byId.forEach((t) => sorted.push(t))
    if (sorted.length === blockLen) {
      messages.splice(i + 1, blockLen, ...sorted)
      i = end - 1
    }
  }
}

function normalizeAgentMessagesForToolProtocol(messages) {
  if (!Array.isArray(messages) || messages.length < 2) return
  mergeConsecutiveToolOnlyAssistants(messages)
  reorderToolMessagesAfterAssistant(messages)
}

// ─── Agent 实例及订阅 ──────────────────────────────────────────────────────────
let agent = null

function initAgent() {
  agent = createAgent()
  threadId.value = agent.threadId
  agent.subscribe({
    onTextMessageStartEvent({ event }) {
      displayMessages.push(reactive({ id: event.messageId, role: 'assistant', content: '', streaming: true }))
      scrollToBottom()
    },
    onTextMessageContentEvent({ event, textMessageBuffer }) {
      const bubble = displayMessages.find(m => m.id === event.messageId && m.role === 'assistant')
      if (bubble) { bubble.content = textMessageBuffer; scrollToBottom() }
    },
    onTextMessageEndEvent({ event, textMessageBuffer }) {
      const bubble = displayMessages.find(m => m.id === event.messageId && m.role === 'assistant')
      if (bubble) {
        if (textMessageBuffer != null && textMessageBuffer !== '') bubble.content = textMessageBuffer
        bubble.streaming = false
        scrollToBottom()
      }
    },
    onToolCallStartEvent({ event }) {
      ensureToolCallRow(event.toolCallId, event.toolCallName)
      scrollToBottom()
    },
    onToolCallArgsEvent({ event, toolCallBuffer, toolCallName }) {
      const row = ensureToolCallRow(event.toolCallId, toolCallName)
      row.argsRaw = toolCallBuffer || ''
      scrollToBottom()
    },
    onToolCallEndEvent({ event, toolCallName, toolCallArgs }) {
      const row = ensureToolCallRow(event.toolCallId, toolCallName)
      row.args = toolCallArgs ?? null
      row.phase = 'await_result'
      applyPlanNotebookTool(toolCallName, toolCallArgs, null)
      // #region agent log
      dbgLog('AgentChat.vue:onToolCallEndEvent', 'TOOL_CALL_END entered (initAgent)', {
        hypothesisId: 'H1,H2',
        toolCallId: event.toolCallId,
        toolCallName,
        isHitl: HITL_TOOLS.has(toolCallName),
        argKeys: toolCallArgs && typeof toolCallArgs === 'object' ? Object.keys(toolCallArgs) : null,
        displayCountBefore: displayMessages.length
      })
      // #endregion
      if (HITL_TOOLS.has(toolCallName)) {
        const hitlRow = reactive({
          id: crypto.randomUUID(), role: 'hitl',
          toolCallId: event.toolCallId, toolName: toolCallName,
          args: toolCallArgs, answered: false, answer: null
        })
        displayMessages.push(hitlRow)
        // #region agent log
        dbgLog('AgentChat.vue:onToolCallEndEvent', 'HITL row pushed (initAgent)', {
          hypothesisId: 'H1,H2',
          pushedId: hitlRow.id,
          pushedToolName: hitlRow.toolName,
          displayCountAfter: displayMessages.length,
          snapshot: displayMessages.map(m => ({ id: m.id, role: m.role, toolName: m.toolName, phase: m.phase }))
        })
        nextTick(() => {
          const stillThere = displayMessages.some(m => m.id === hitlRow.id)
          // #region agent log
          dbgLog('AgentChat.vue:onToolCallEndEvent', 'nextTick after HITL push (initAgent)', {
            hypothesisId: 'H1,H2',
            stillThere,
            displayCountNow: displayMessages.length,
            hitlRowsCount: displayMessages.filter(m => m.role === 'hitl').length,
            snapshot: displayMessages.map(m => ({ id: m.id, role: m.role, toolName: m.toolName, phase: m.phase }))
          })
          // #endregion
        })
        // #endregion
      }
      scrollToBottom()
    },
    onToolCallResultEvent({ event }) {
      const row = ensureToolCallRow(event.toolCallId, null)
      row.result = event.content
      row.phase = 'done'
      applyPlanNotebookTool(row.toolName, row.args, event.content)
      autoDismissUnansweredHitl(event.toolCallId)
      scrollToBottom()
    },
    onRunErrorEvent({ event }) { errorMsg.value = (event && event.message) || 'Agent 运行出错' },
    onRawEvent({ event }) {
      const raw = event && event.rawEvent
      if (raw == null || typeof raw !== 'object') return

      if (raw.type === 'subagent_progress' && typeof raw.stage === 'string') {
        const row = latestSubAgentProgressRow()
        if (row) {
          pushSubAgentProgress(row, raw.stage.trim())
          scrollToBottom()
        }
        return
      }
      if (raw.type === 'subagent_tool_result' && typeof raw.tool === 'string' && typeof raw.result === 'string') {
        appendToolBypassResult(raw.tool, raw.result)
        scrollToBottom()
        return
      }

      const err =
        typeof raw.error === 'string'
          ? raw.error
          : raw.error != null &&
              typeof raw.error === 'object' &&
              typeof raw.error.message === 'string'
            ? raw.error.message
            : typeof raw.message === 'string'
              ? raw.message
              : null
      if (err && String(err).trim()) errorMsg.value = String(err).trim()
    },
    onRunFailed({ error }) {
      if (error?.name !== 'AbortError') errorMsg.value = error?.message || '请求失败，请稍后重试'
    }
  })
}

initAgent()

// ─── 新建对话 ──────────────────────────────────────────────────────────────────
function newConversation() {
  agent?.abortRun()
  displayMessages.splice(0)
  resetPlanNotebookPanel()
  inputText.value = ''
  errorMsg.value = ''
  isRunning.value = false
  isFirstMessage.value = true // 重置第一条消息标记
  initAgent()
}

// ─── 发送消息 ───────────────────────────────────────────────────────────────────
async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || isRunning.value || hasPendingHitl.value) return
  inputText.value = ''
  if (inputRef.value) inputRef.value.style.height = 'auto'

  const msgId = crypto.randomUUID()
  // 加入展示列表
  displayMessages.push({ id: msgId, role: 'user', content: text })
  // 加入 agent 消息历史（HttpAgent 发送时使用）
  agent.messages.push({ id: msgId, role: 'user', content: text })
  scrollToBottom()
  await doRun()
}

// ─── HITL 提交 ──────────────────────────────────────────────────────────────────
async function onHitlSubmit({ toolCallId, answer, displayContent }) {
  if (!toolCallId) {
    errorMsg.value = '内部错误：缺少 toolCallId，无法回填人机交互结果'
    return
  }
  const hitlMsg = displayMessages.find(m => m.role === 'hitl' && m.toolCallId === toolCallId)
  if (hitlMsg) { hitlMsg.answered = true; hitlMsg.answer = answer }

  const trace = displayMessages.find(m => m.role === 'tool-call' && m.toolCallId === toolCallId)
  if (trace) {
    trace.phase = 'done'
    trace.result = typeof answer === 'string' ? answer : JSON.stringify(answer)
  }

  displayMessages.push({ id: crypto.randomUUID(), role: 'tool-answer', displayContent: displayContent || answer })
  scrollToBottom()

  // 将工具结果加入 agent 消息历史（避免 content 为空串，减少与下游序列化/模型校验的边界问题）
  const toolPayload = typeof answer === 'string' ? answer : JSON.stringify(answer ?? null)
  agent.messages.push({
    id: crypto.randomUUID(),
    role: 'tool',
    content: toolPayload === '' ? ' ' : toolPayload,
    toolCallId
  })

  await doRun()
}

// ─── 核心：运行 ─────────────────────────────────────────────────────────────────
async function doRun() {
  isRunning.value = true
  errorMsg.value = ''
  try {
    normalizeAgentMessagesForToolProtocol(agent.messages)
    await agent.runAgent()
    
    // 第一条消息发送完成后，刷新会话列表
    if (isFirstMessage.value) {
      isFirstMessage.value = false
      await loadSessions()
    }
  } catch (err) {
    if (err?.name !== 'AbortError') errorMsg.value = err?.message || '请求失败，请稍后重试'
  } finally {
    isRunning.value = false
    scrollToBottom()
  }
}

// ─── 生命周期 ───────────────────────────────────────────────────────────────────
onBeforeUnmount(() => agent?.abortRun())

onMounted(() => {
  loadSessions()
})

// ══════════════════════════════════════════════════════════════════════════════
// HITL 子组件（内联 defineComponent，script setup 作用域内自动注册）
// ══════════════════════════════════════════════════════════════════════════════

// ─── AskUserCard ──────────────────────────────────────────────────────────────
// 支持两种形态：
//   1) 单问题：question + interactive_type（text/select/multiSelect/dateTime/url）
//   2) 多字段表单：fields 数组，每项 {name,label,type,placeholder,unit,options,required,date_time_type,default_value}
const AskUserCard = defineComponent({
  name: 'AskUserCard',
  props: { toolCallId: String, args: Object, answered: Boolean, answer: [String, Array], autoDismissed: Boolean },
  emits: ['submit'],
  setup(props, { emit }) {
    // #region agent log
    const __askInst = getCurrentInstance()
    try {
      dbgLog('AgentChat.vue:AskUserCard.setup', 'Card setup() invoked', {
        hypothesisId: 'H13,H14',
        toolCallId: props.toolCallId,
        hasArgs: props.args != null,
        argType: typeof props.args,
        argKeys: props.args && typeof props.args === 'object' ? Object.keys(props.args) : null,
        argFieldsIsArray: Array.isArray(props.args?.fields),
        argFieldsLen: Array.isArray(props.args?.fields) ? props.args.fields.length : null,
        answered: props.answered,
        hasRenderFn: typeof __askInst?.render === 'function',
        hasTemplateOption: typeof __askInst?.type?.template === 'string',
        templateLen: typeof __askInst?.type?.template === 'string' ? __askInst.type.template.length : null
      })
    } catch (e) {
      dbgLog('AgentChat.vue:AskUserCard.setup', 'setup log error', { err: String(e) })
    }
    // #endregion
    // 单问题模式使用的状态
    const selected = ref(null)
    const selectedMulti = ref([])
    const dateValue = ref('')
    const textValue = ref('')

    // 多字段表单模式使用的状态：{ [name]: value }
    const fieldValues = reactive({})
    // 对 type=multiSelect 的字段，存数组
    const fieldMultiValues = reactive({})

    const fields = computed(() => {
      const list = props.args?.fields
      return Array.isArray(list) && list.length > 0 ? list : null
    })
    const isFormMode = computed(() => fields.value != null)

    const type = computed(() => props.args?.interactive_type || 'text')
    const question = computed(() => props.args?.question || '')
    const options = computed(() => props.args?.options || [])
    const dtType = computed(() => {
      const t = props.args?.date_time_type || 'datetime'
      return t === 'date' ? 'date' : t === 'time' ? 'time' : 'datetime-local'
    })

    onMounted(() => {
      // #region agent log
      try {
        const allCards = document.querySelectorAll('.hitl-ask-card')
        const rows = document.querySelectorAll('.message-row.hitl')
        const elAtInstance = __askInst?.vnode?.el || __askInst?.proxy?.$el
        const subTree = __askInst?.subTree
        dbgLog('AgentChat.vue:AskUserCard.onMounted', 'Card mounted', {
          hypothesisId: 'H13,H14',
          toolCallId: props.toolCallId,
          isFormMode: isFormMode.value,
          fieldsLen: Array.isArray(fields.value) ? fields.value.length : null,
          allHitlAskCardsInDom: allCards.length,
          allHitlRowsInDom: rows.length,
          instanceElTag: elAtInstance?.tagName || String(elAtInstance),
          instanceElIsComment: elAtInstance?.nodeType === 8,
          instanceElTextContent: elAtInstance?.textContent?.slice(0, 40),
          instanceElIsConnected: elAtInstance?.isConnected,
          subTreeType: subTree ? String(subTree.type) : null,
          subTreeChildrenLen: Array.isArray(subTree?.children) ? subTree.children.length : null,
          rowsOuterHTMLSnippet: Array.from(rows).slice(-3).map(r => r.outerHTML.slice(0, 200))
        })
      } catch (_) { /* noop */ }
      // #endregion
      if (props.args?.default_value) dateValue.value = props.args.default_value
      // 表单模式：按 field 预填 default_value
      if (isFormMode.value) {
        for (const f of fields.value) {
          if (!f || !f.name) continue
          if (f.type === 'multiSelect') {
            fieldMultiValues[f.name] = []
          } else {
            fieldValues[f.name] = f.default_value != null ? String(f.default_value) : ''
          }
        }
      }
    })

    // #region agent log
    onUnmounted(() => {
      dbgLog('AgentChat.vue:AskUserCard.onUnmounted', 'Card unmounted', {
        hypothesisId: 'H9,H10',
        toolCallId: props.toolCallId
      })
    })
    watch(() => props.args, (newVal, oldVal) => {
      dbgLog('AgentChat.vue:AskUserCard.watchArgs', 'args changed', {
        hypothesisId: 'H12',
        toolCallId: props.toolCallId,
        hadNew: newVal != null,
        newKeys: newVal && typeof newVal === 'object' ? Object.keys(newVal) : null,
        hadOld: oldVal != null
      })
    })
    // #endregion

    function toggleMulti(val) {
      const i = selectedMulti.value.indexOf(val)
      if (i >= 0) selectedMulti.value.splice(i, 1)
      else selectedMulti.value.push(val)
    }

    function toggleFieldMulti(fieldName, val) {
      const arr = fieldMultiValues[fieldName] || (fieldMultiValues[fieldName] = [])
      const i = arr.indexOf(val)
      if (i >= 0) arr.splice(i, 1)
      else arr.push(val)
    }

    function fieldDtType(f) {
      const t = f?.date_time_type || 'datetime'
      return t === 'date' ? 'date' : t === 'time' ? 'time' : 'datetime-local'
    }

    /** 表单模式：把所有字段收集成结构化答案 + 展示文案 */
    function collectFormAnswer() {
      const structured = {}
      const displayParts = []
      for (const f of fields.value) {
        if (!f || !f.name) continue
        const label = f.label || f.name
        const unit = f.unit ? ' ' + f.unit : ''
        let value
        let displayValue
        if (f.type === 'multiSelect') {
          const arr = fieldMultiValues[f.name] || []
          value = arr.slice()
          const labels = arr.map(v => (f.options || []).find(o => o.value === v)?.label || v)
          displayValue = labels.join('、')
        } else if (f.type === 'select') {
          const raw = fieldValues[f.name]
          value = raw == null ? '' : String(raw)
          displayValue = (f.options || []).find(o => o.value === value)?.label || value
        } else {
          // text / number / url / dateTime：统一按字符串收敛，避免 number 值无 trim 抛错
          const raw = fieldValues[f.name]
          value = raw == null ? '' : String(raw).trim()
          displayValue = value
        }
        const required = f.required !== false
        const empty = f.type === 'multiSelect' ? (!value || value.length === 0) : !value
        if (required && empty) {
          return { error: `请填写：${label}` }
        }
        structured[f.name] = value
        if (!empty) displayParts.push(`${label}: ${displayValue}${unit}`)
      }
      return {
        answer: JSON.stringify(structured),
        display: displayParts.join('；') || '（已提交）'
      }
    }

    const formError = ref('')

    function submit() {
      if (isFormMode.value) {
        let r
        try {
          r = collectFormAnswer()
        } catch (e) {
          formError.value = '提交失败：' + (e && e.message ? e.message : String(e))
          return
        }
        if (r.error) { formError.value = r.error; return }
        formError.value = ''
        emit('submit', { toolCallId: props.toolCallId, answer: r.answer, displayContent: r.display })
        return
      }
      let answer, display
      if (type.value === 'select') {
        answer = selected.value || textValue.value
        display = options.value.find(o => o.value === answer)?.label || answer
      } else if (type.value === 'multiSelect') {
        const labels = selectedMulti.value.map(v => options.value.find(o => o.value === v)?.label || v)
        answer = JSON.stringify(selectedMulti.value)
        display = labels.join('、') || '（未选择）'
      } else if (type.value === 'dateTime') {
        answer = display = dateValue.value
      } else if (type.value === 'url') {
        answer = display = selected.value || textValue.value
      } else {
        answer = display = (textValue.value || '').trim()
      }
      if (!answer) return
      emit('submit', { toolCallId: props.toolCallId, answer, displayContent: display })
    }

    return {
      type, question, options, dtType, selected, selectedMulti, dateValue, textValue, toggleMulti,
      fields, isFormMode, fieldValues, fieldMultiValues, toggleFieldMulti, fieldDtType, formError,
      submit
    }
  },
  template: `
    <div class="hitl-ask-card">
      <div class="hitl-header"><span class="hitl-icon">❓</span><span class="hitl-label">需要你的输入</span></div>
      <div v-if="question" class="hitl-question">{{ question }}</div>
      <div v-if="!answered" class="hitl-body">
        <!-- 多字段表单模式 -->
        <template v-if="isFormMode">
          <div v-for="f in fields" :key="f.name" class="hitl-form-field">
            <label class="hitl-form-label">
              <span>{{ f.label || f.name }}</span>
              <span v-if="f.required === false" class="hitl-form-optional">（选填）</span>
            </label>
            <template v-if="f.type === 'select'">
              <div class="option-list">
                <label v-for="opt in (f.options || [])" :key="opt.value" class="option-item">
                  <input type="radio" v-model="fieldValues[f.name]" :value="opt.value" /><span>{{ opt.label }}</span>
                </label>
              </div>
            </template>
            <template v-else-if="f.type === 'multiSelect'">
              <div class="option-list">
                <label v-for="opt in (f.options || [])" :key="opt.value" class="option-item">
                  <input type="checkbox"
                         :checked="(fieldMultiValues[f.name] || []).includes(opt.value)"
                         @change="toggleFieldMulti(f.name, opt.value)" /><span>{{ opt.label }}</span>
                </label>
              </div>
            </template>
            <template v-else-if="f.type === 'dateTime'">
              <input v-model="fieldValues[f.name]" :type="fieldDtType(f)" class="hitl-datetime-input" />
            </template>
            <template v-else>
              <!-- text / number / url / 缺省：单行输入 -->
              <div class="hitl-input-with-unit">
                <input v-model="fieldValues[f.name]"
                       :type="f.type === 'number' ? 'number' : (f.type === 'url' ? 'url' : 'text')"
                       class="hitl-text-input"
                       :placeholder="f.placeholder || ('请输入' + (f.label || ''))" />
                <span v-if="f.unit" class="hitl-input-unit">{{ f.unit }}</span>
              </div>
            </template>
          </div>
          <div v-if="formError" class="hitl-form-error">{{ formError }}</div>
        </template>
        <!-- 单问题模式 -->
        <template v-else>
          <template v-if="type === 'select'">
            <div class="option-list">
              <label v-for="opt in options" :key="opt.value" class="option-item">
                <input type="radio" v-model="selected" :value="opt.value" /><span>{{ opt.label }}</span>
              </label>
            </div>
            <input v-if="!options.length" v-model="textValue" class="hitl-text-input" placeholder="请输入..." />
          </template>
          <template v-else-if="type === 'multiSelect'">
            <div class="option-list">
              <label v-for="opt in options" :key="opt.value" class="option-item">
                <input type="checkbox" :checked="selectedMulti.includes(opt.value)"
                       @change="toggleMulti(opt.value)" /><span>{{ opt.label }}</span>
              </label>
            </div>
          </template>
          <template v-else-if="type === 'dateTime'">
            <input v-model="dateValue" :type="dtType" class="hitl-datetime-input" />
          </template>
          <template v-else-if="type === 'url'">
            <div class="option-list">
              <label v-for="opt in options" :key="opt.value" class="option-item">
                <input type="radio" v-model="selected" :value="opt.value" /><span>{{ opt.label }}</span>
              </label>
            </div>
            <input v-if="!options.length" v-model="textValue" type="url"
                   class="hitl-text-input" placeholder="https://..." />
          </template>
          <template v-else>
            <textarea v-model="textValue" class="hitl-text-input hitl-text-area"
                      rows="2" placeholder="请输入..."></textarea>
          </template>
        </template>
        <button type="button" class="hitl-submit-btn" @click="submit">确认</button>
      </div>
      <div v-else class="hitl-answered">
        <template v-if="autoDismissed">⏩ 已由系统自动处理</template>
        <template v-else>✅ 已回复</template>
      </div>
    </div>`
})

// ─── ApproveActionCard ─────────────────────────────────────────────────────────
const ApproveActionCard = defineComponent({
  name: 'ApproveActionCard',
  props: { toolCallId: String, args: Object, answered: Boolean, answer: String, autoDismissed: Boolean },
  emits: ['submit'],
  setup(props, { emit }) {
    const action = computed(() => props.args?.action || '未知操作')
    const payload = computed(() => props.args?.payload || {})
    const reason = computed(() => props.args?.reason || '')
    const approve = () => emit('submit', { toolCallId: props.toolCallId, answer: 'approved', displayContent: `同意：${action.value}` })
    const reject  = () => emit('submit', { toolCallId: props.toolCallId, answer: 'rejected', displayContent: `拒绝：${action.value}` })
    return { action, payload, reason, approve, reject }
  },
  template: `
    <div class="hitl-approve-card">
      <div class="hitl-header"><span class="hitl-icon">🔐</span><span class="hitl-label">需要你的授权</span></div>
      <div class="approve-action-name">{{ action }}</div>
      <div v-if="reason" class="approve-reason">{{ reason }}</div>
      <div class="approve-payload">
        <div v-for="(val, key) in payload" :key="key" class="payload-row">
          <span class="payload-key">{{ key }}</span>
          <span class="payload-val">{{ typeof val === 'object' ? JSON.stringify(val) : val }}</span>
        </div>
      </div>
      <div v-if="!answered" class="approve-buttons">
        <button class="approve-btn" @click="approve">✅ 同意</button>
        <button class="reject-btn" @click="reject">❌ 拒绝</button>
      </div>
      <div v-else class="hitl-answered">
        <template v-if="autoDismissed">⏩ 已由系统自动处理</template>
        <template v-else>{{ answer === 'approved' ? '✅ 已同意' : '❌ 已拒绝' }}</template>
      </div>
    </div>`
})

// ─── ClarifyRequirementCard ────────────────────────────────────────────────────
const ClarifyRequirementCard = defineComponent({
  name: 'ClarifyRequirementCard',
  props: { toolCallId: String, args: Object, answered: Boolean, answer: String, autoDismissed: Boolean },
  emits: ['submit'],
  setup(props, { emit }) {
    const question = computed(() => props.args?.question || '')
    const options  = computed(() => props.args?.options || [])
    const selected  = ref('')
    const freeInput = ref('')
    const submit = () => {
      const answer = selected.value || freeInput.value
      if (!answer) return
      emit('submit', { toolCallId: props.toolCallId, answer, displayContent: answer })
    }
    return { question, options, selected, freeInput, submit }
  },
  template: `
    <div class="hitl-clarify-card">
      <div class="hitl-header"><span class="hitl-icon">💬</span><span class="hitl-label">需要澄清需求</span></div>
      <div class="hitl-question">{{ question }}</div>
      <div v-if="!answered" class="hitl-body">
        <div v-if="options.length" class="option-list">
          <label v-for="opt in options" :key="opt" class="option-item">
            <input type="radio" v-model="selected" :value="opt" /><span>{{ opt }}</span>
          </label>
        </div>
        <input v-model="freeInput" class="hitl-text-input"
               :placeholder="options.length ? '或者自由输入...' : '请输入...'" />
        <button class="hitl-submit-btn" @click="submit">确认</button>
      </div>
      <div v-else class="hitl-answered">
        <template v-if="autoDismissed">⏩ 已由系统自动处理</template>
        <template v-else>✅ 已回复</template>
      </div>
    </div>`
})

// ─── GenericHitlFallbackCard（未单独适配的 HITL 工具名）──────────────────────────
const GenericHitlFallbackCard = defineComponent({
  name: 'GenericHitlFallbackCard',
  props: { toolCallId: String, toolName: String, args: Object, answered: Boolean, answer: [String, Object], autoDismissed: Boolean },
  emits: ['submit'],
  setup(props, { emit }) {
    const rawInput = ref('')
    const argsText = computed(() => {
      try {
        return JSON.stringify(props.args ?? {}, null, 2)
      } catch {
        return String(props.args)
      }
    })
    function submit() {
      const answer = rawInput.value.trim()
      if (!answer) return
      emit('submit', { toolCallId: props.toolCallId, answer, displayContent: answer.slice(0, 200) })
    }
    return { rawInput, argsText, submit }
  },
  template: `
    <div class="hitl-generic-fallback-card">
      <div class="hitl-header"><span class="hitl-icon">🧩</span><span class="hitl-label">人机交互（通用）</span></div>
      <div class="hitl-generic-name">工具 <code>{{ toolName }}</code></div>
      <div class="hitl-generic-hint">该工具尚未配置专用界面，以下为调用参数；请填写要回传给模型的内容（通常为 JSON 或简短文本）。</div>
      <pre class="hitl-generic-args">{{ argsText }}</pre>
      <div v-if="!answered" class="hitl-body">
        <textarea v-model="rawInput" class="hitl-generic-textarea" rows="4" placeholder="工具返回内容..."></textarea>
        <button class="hitl-submit-btn" @click="submit">提交并继续</button>
      </div>
      <div v-else class="hitl-answered">
        <template v-if="autoDismissed">⏩ 已由系统自动处理</template>
        <template v-else>✅ 已回复</template>
      </div>
    </div>`
})
</script>

<style scoped>
.agent-chat { display: flex; flex-direction: row; height: 100%; background: #f0f2f5; overflow: hidden; }

/* 侧边栏 */
.sidebar {
  width: 260px;
  background: white;
  border-right: 1px solid #e8ecf0;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  overflow: hidden;
}
.sidebar-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 16px;
  border-bottom: 1px solid #e8ecf0;
  flex-shrink: 0;
}
.sidebar-title {
  font-size: 14px;
  font-weight: 600;
  color: #2c3e50;
}
.sidebar-refresh-btn {
  background: none;
  border: none;
  font-size: 16px;
  cursor: pointer;
  padding: 4px;
  border-radius: 6px;
  transition: background .2s;
}
.sidebar-refresh-btn:hover:not(:disabled) {
  background: #f0f2f5;
}
.sidebar-refresh-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
.sessions-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}
.sessions-loading,
.sessions-empty {
  padding: 20px 16px;
  text-align: center;
  font-size: 13px;
  color: #95a5a6;
}
.session-item {
  padding: 12px 16px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
  transition: background .15s;
  border-left: 3px solid transparent;
}
.session-item:hover {
  background: #f8f9fa;
}
.session-item.active {
  background: #f0f4ff;
  border-left-color: #667eea;
}
.session-title {
  font-size: 14px;
  color: #2c3e50;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-bottom: 4px;
}
.session-time {
  font-size: 12px;
  color: #95a5a6;
}

/* 主聊天区 */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 头部 */
.chat-header {
  display: flex; justify-content: space-between; align-items: center;
  padding: 14px 20px; background: white; border-bottom: 1px solid #e8ecf0; flex-shrink: 0;
}
.header-left { display: flex; align-items: center; gap: 10px; }
.header-icon { font-size: 22px; }
.header-title { font-size: 18px; font-weight: 600; color: #2c3e50; }
.thread-id { font-size: 12px; color: #95a5a6; background: #ecf0f1; padding: 2px 8px; border-radius: 10px; cursor: default; }
.new-chat-btn { padding: 7px 16px; background: #667eea; color: white; border: none; border-radius: 8px; font-size: 14px; cursor: pointer; transition: background .2s; }
.new-chat-btn:hover:not(:disabled) { background: #5a6fd6; }
.new-chat-btn:disabled { background: #bdc3c7; cursor: not-allowed; }

/* 消息区 */
.messages-area { flex: 1; overflow-y: auto; padding: 20px 16px; display: flex; flex-direction: column; gap: 14px; min-height: 0; }

.plan-notebook-card {
  border-radius: 14px;
  border: 1px solid #c5d4f0;
  background: linear-gradient(145deg, #f7f9ff 0%, #eef3fb 100%);
  padding: 14px 16px 16px;
  box-shadow: 0 2px 10px rgba(59, 91, 219, 0.08);
}
.plan-notebook-head {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 8px;
}
.plan-notebook-icon { font-size: 22px; line-height: 1; flex-shrink: 0; }
.plan-notebook-head-text { flex: 1; min-width: 0; }
.plan-notebook-kicker {
  font-size: 11px;
  font-weight: 600;
  color: #5b6fa8;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}
.plan-notebook-title {
  font-size: 16px;
  font-weight: 600;
  color: #1e2a4a;
  line-height: 1.35;
  word-break: break-word;
}
.plan-notebook-collapse {
  flex-shrink: 0;
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 8px;
  border: 1px solid #b8c8ea;
  background: white;
  color: #3b5bdb;
  cursor: pointer;
}
.plan-notebook-collapse:hover { background: #f0f4ff; }
.plan-notebook-meta { margin-bottom: 12px; }
.plan-notebook-desc,
.plan-notebook-outcome {
  font-size: 13px;
  line-height: 1.55;
  color: #3d4f6f;
  margin: 0 0 8px;
}
.plan-notebook-outcome:last-child { margin-bottom: 0; }
.plan-notebook-label {
  display: inline-block;
  font-size: 11px;
  font-weight: 600;
  color: #5b6fa8;
  margin-right: 6px;
}
.plan-notebook-steps {
  margin: 0;
  padding-left: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.plan-notebook-step {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 10px 12px;
  border-radius: 10px;
  background: white;
  border: 1px solid #dfe6f5;
}
.plan-notebook-step.state-done { border-color: #b8dfc4; background: #f4fbf6; }
.plan-notebook-step.state-in_progress { border-color: #c9b8f0; background: #faf7ff; }
.plan-notebook-step.state-abandoned { opacity: 0.75; border-style: dashed; }
.plan-step-badge {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 999px;
  background: #e8ecf5;
  color: #4a5570;
}
.plan-notebook-step.state-done .plan-step-badge { background: #d4edda; color: #1e6f34; }
.plan-notebook-step.state-in_progress .plan-step-badge { background: #e8ddff; color: #5b2fc9; }
.plan-notebook-step.state-abandoned .plan-step-badge { background: #fdecea; color: #a02828; }
.plan-step-body { min-width: 0; flex: 1; }
.plan-step-name { font-size: 14px; font-weight: 600; color: #1e2a4a; line-height: 1.4; word-break: break-word; }
.plan-step-desc { font-size: 12px; color: #5c6b88; margin-top: 4px; line-height: 1.45; word-break: break-word; }
.plan-notebook-empty-steps { font-size: 13px; color: #6b7a99; margin: 0; }
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; flex: 1; color: #bdc3c7; }
.empty-icon { font-size: 48px; margin-bottom: 12px; }
.empty-text { font-size: 15px; }

/* 消息行 */
.message-row { display: flex; }
.message-row.user { justify-content: flex-end; }
.message-row.assistant, .message-row.hitl, .message-row.tool-call-msg { justify-content: flex-start; }

/* 子 Agent 调用面板（与普通工具区分） */
.subagent-call-panel {
  margin-left: 30px;
  max-width: min(560px, calc(100% - 30px));
  background: linear-gradient(135deg, #f0fdf9 0%, #ecfeff 100%);
  border: 1px solid #a5e8dc;
  border-radius: 14px;
  border-left: 4px solid #0d9488;
  box-shadow: 0 2px 10px rgba(13, 148, 136, 0.08);
  padding: 14px 16px;
  box-sizing: border-box;
}
.subagent-call-head {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 8px;
}
.subagent-call-icon {
  font-size: 22px;
  line-height: 1;
  flex-shrink: 0;
}
.subagent-call-head-text {
  flex: 1;
  min-width: 0;
}
.subagent-call-kicker {
  font-size: 11px;
  font-weight: 700;
  color: #0f766e;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  margin-bottom: 2px;
}
.subagent-call-title {
  font-size: 15px;
  font-weight: 700;
  color: #134e4a;
  line-height: 1.35;
}
.subagent-status {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 999px;
}
.subagent-status-run {
  background: #ccfbf1;
  color: #0f766e;
}
.subagent-status-done {
  background: #d1fae5;
  color: #047857;
}
.subagent-call-task {
  margin: 0 0 10px;
  font-size: 13px;
  line-height: 1.55;
  color: #115e59;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.65);
  border-radius: 8px;
  border: 1px solid rgba(13, 148, 136, 0.15);
  max-height: 9em;
  overflow-y: auto;
}
.subagent-progress-inline {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 8px;
  font-size: 13px;
  color: #0f766e;
  max-width: 100%;
}
.subagent-progress-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #14b8a6;
  animation: subagent-progress-pulse 1.2s ease-in-out infinite;
  flex-shrink: 0;
}
@keyframes subagent-progress-pulse {
  0%, 100% { opacity: 0.35; transform: scale(0.88); }
  50%      { opacity: 1;    transform: scale(1.08); }
}
.subagent-progress-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-weight: 500;
}
.subagent-call-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 2px 0 6px;
  padding: 4px 0;
  border: none;
  background: none;
  font-size: 12px;
  font-weight: 600;
  color: #0f766e;
  cursor: pointer;
  font-family: inherit;
}
.subagent-call-toggle:hover {
  text-decoration: underline;
}
.subagent-call-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 4px;
}
.subagent-call-block-title {
  font-size: 11px;
  font-weight: 600;
  color: #5eaaa4;
  letter-spacing: 0.04em;
  margin-bottom: 4px;
}
.subagent-progress-list {
  margin: 0;
  padding-left: 20px;
  font-size: 12px;
  line-height: 1.55;
  color: #134e4a;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.subagent-progress-list li { margin: 0; }
.subagent-call-code {
  margin: 0;
  font-size: 11px;
  line-height: 1.45;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid #99f6e4;
  border-radius: 8px;
  padding: 8px 10px;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
  color: #134e4a;
}

/* 普通工具调用面板 */
.tool-call-panel {
  margin-left: 30px;
  max-width: min(560px, calc(100% - 30px));
  background: #fffef8;
  border: 1px solid #e8e0c8;
  border-radius: 12px;
  border-left: 4px solid #c9a227;
  box-shadow: 0 1px 6px rgba(0, 0, 0, 0.06);
  /* padding: 2px 2px; */
  padding-left: 10px;
  padding-right: 10px;
  box-sizing: border-box;
}
.tool-call-panel-hitl {
  background: #f8f7ff;
  border-color: #d4d0f0;
  border-left-color: #7c6fd6;
}
.tool-badge-hitl {
  font-size: 10px;
  font-weight: 700;
  padding: 2px 7px;
  border-radius: 6px;
  background: #e8e4ff;
  color: #5b4fc9;
  letter-spacing: 0.02em;
}
.tool-call-title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  /* margin-bottom: 4px; */
}
.tool-call-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 4px 0 8px;
  /* padding: 4px 0; */
  border: none;
  background: none;
  font-size: 12px;
  font-weight: 600;
  color: #6b5f2a;
  cursor: pointer;
  font-family: inherit;
}
.tool-call-panel-hitl .tool-call-toggle {
  color: #5b4fc9;
}
.tool-call-toggle:hover {
  text-decoration: underline;
}
.tool-call-toggle-icon {
  display: inline-block;
  transition: transform 0.15s ease;
  transform: rotate(0deg);
  font-size: 10px;
  line-height: 1;
}
.tool-call-toggle-icon.open {
  transform: rotate(90deg);
}
.tool-call-wrench { font-size: 16px; line-height: 1; }
.tool-call-heading { font-size: 12px; font-weight: 600; color: #8a7a40; letter-spacing: 0.02em; }
.tool-call-fn {
  font-size: 13px;
  background: #f5f0e0;
  color: #5c4d1a;
  padding: 2px 8px;
  border-radius: 6px;
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
}
.tool-status {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 999px;
  margin-left: auto;
}
.tool-status-run {
  background: #fff3cd;
  color: #856404;
}
.tool-status-ok {
  background: #d4edda;
  color: #155724;
}
.tool-call-progress-inline {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 2px 0 6px;
  font-size: 12px;
  color: #7a6e4e;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tool-call-progress-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c9a227;
  animation: tool-progress-pulse 1.2s ease-in-out infinite;
  flex-shrink: 0;
}
@keyframes tool-progress-pulse {
  0%, 100% { opacity: 0.35; transform: scale(0.85); }
  50%      { opacity: 1;    transform: scale(1.1); }
}
.tool-call-progress-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.tool-call-progress-list {
  margin: 0;
  padding-left: 20px;
  font-size: 12px;
  line-height: 1.55;
  color: #5c4d1a;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.tool-call-progress-list li { margin: 0; }
.tool-call-body { display: flex; flex-direction: column; gap: 10px; }
.tool-call-block{
  padding-bottom: 10px;
}
.tool-bypass-markdown-card {
  margin-left: 30px;
  margin-top: -8px;
  max-width: min(560px, calc(100% - 30px));
  background: #ffffff;
  border: 1px solid #dce6ff;
  border-left: 4px solid #5b8def;
  border-radius: 10px;
  padding: 10px 12px;
  box-sizing: border-box;
}
.tool-bypass-markdown-title {
  font-size: 12px;
  font-weight: 600;
  color: #3f63a8;
  margin-bottom: 8px;
}
.tool-bypass-markdown-content {
  font-size: 13px;
  color: #2c3e50;
  line-height: 1.6;
}
.tool-bypass-markdown-content :deep(p) { margin: 0.35em 0; }
.tool-bypass-markdown-content :deep(p:first-child) { margin-top: 0; }
.tool-bypass-markdown-content :deep(p:last-child) { margin-bottom: 0; }
.tool-bypass-markdown-content :deep(ul),
.tool-bypass-markdown-content :deep(ol) { margin: 0.35em 0 0.35em 1.25em; padding: 0; }
.tool-bypass-markdown-content :deep(code) {
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
  font-size: 12px;
  background: #f6f8fa;
  border: 1px solid #eaeef2;
  border-radius: 6px;
  padding: 1px 6px;
}
.tool-call-block-title {
  font-size: 11px;
  font-weight: 600;
  color: #7a6e4e;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  margin-bottom: 4px;

}
.tool-call-code {
  margin: 0;
  font-size: 12px;
  line-height: 1.45;
  background: #faf8f2;
  border: 1px solid #ebe5d8;
  border-radius: 8px;
  padding: 8px 10px;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
  color: #2c3e50;
}

/* 用户气泡 */
.bubble { max-width: 68%; padding: 10px 14px; border-radius: 16px; font-size: 14px; line-height: 1.6; word-break: break-word; }
.user-bubble { background: #667eea; color: white; border-bottom-right-radius: 4px; }
.tool-answer-bubble { display: flex; align-items: center; gap: 8px; font-size: 13px; background: rgba(102,126,234,.75); max-width: 52%; }
.tool-answer-label { font-size: 11px; background: rgba(255,255,255,.25); padding: 1px 7px; border-radius: 8px; white-space: nowrap; }

/* 助手气泡 */
.assistant-bubble { display: flex; gap: 10px; align-items: flex-start; max-width: 78%; }
.bubble-avatar { font-size: 20px; flex-shrink: 0; margin-top: 2px; }
.bubble-body { background: white; border-radius: 16px; border-bottom-left-radius: 4px; padding: 10px 14px; box-shadow: 0 1px 4px rgba(0,0,0,.07); min-width: 60px; font-size: 14px; line-height: 1.6; color: #2c3e50; }
.bubble-content-streaming {
  white-space: pre-wrap;
  word-break: break-word;
}
.bubble-content {
  overflow-wrap: anywhere;
  word-break: break-word;
}
.bubble-content :deep(p) { margin: 0.35em 0; }
.bubble-content :deep(p:first-child) { margin-top: 0; }
.bubble-content :deep(p:last-child) { margin-bottom: 0; }
.bubble-content :deep(ul),
.bubble-content :deep(ol) { margin: 0.35em 0 0.35em 1.25em; padding: 0; }
.bubble-content :deep(li) { margin: 0.15em 0; }
.bubble-content :deep(blockquote) {
  margin: 0.35em 0;
  padding: 0.25em 0.75em;
  border-left: 3px solid #d0d7de;
  color: #57606a;
  background: #f6f8fa;
  border-radius: 6px;
}
.bubble-content :deep(a) { color: #3b5bdb; text-decoration: underline; }
.bubble-content :deep(code) {
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
  font-size: 12px;
  background: #f6f8fa;
  border: 1px solid #eaeef2;
  border-radius: 6px;
  padding: 1px 6px;
}
.bubble-content :deep(pre) {
  margin: 0.5em 0;
  padding: 10px 12px;
  background: #0b1020;
  color: #e6edf3;
  border-radius: 10px;
  overflow-x: auto;
}
.bubble-content :deep(pre code) {
  background: transparent;
  border: none;
  padding: 0;
  color: inherit;
  font-size: 12px;
}
.bubble-content :deep(hr) { border: none; border-top: 1px solid #e8ecf0; margin: 0.6em 0; }
.typing-cursor { display: inline-block; color: #667eea; animation: blink .8s step-start infinite; margin-left: 2px; }
@keyframes blink { 50% { opacity: 0; } }
.typing-dots { display: inline-flex; gap: 5px; align-items: center; padding: 4px 0; }
.typing-dots span { width: 7px; height: 7px; background: #adb5bd; border-radius: 50%; animation: bounce 1.2s ease-in-out infinite; }
.typing-dots span:nth-child(2) { animation-delay: .2s; }
.typing-dots span:nth-child(3) { animation-delay: .4s; }
@keyframes bounce { 0%,60%,100% { transform: translateY(0); } 30% { transform: translateY(-6px); } }

/* HITL 卡片公共 */
:deep(.hitl-ask-card),
:deep(.hitl-approve-card),
:deep(.hitl-clarify-card),
:deep(.hitl-generic-fallback-card) {
  background: white; border-radius: 14px; border-left: 4px solid #667eea;
  padding: 16px 18px; box-shadow: 0 2px 10px rgba(0,0,0,.08);
  margin-left: 30px; width: calc(100% - 30px); max-width: 520px; box-sizing: border-box;
}
:deep(.hitl-approve-card) { border-left-color: #e67e22; }
:deep(.hitl-clarify-card) { border-left-color: #1abc9c; }
:deep(.hitl-generic-fallback-card) { border-left-color: #8e7cc3; max-width: 520px; }
:deep(.hitl-generic-fallback-card .hitl-label) { color: #8e7cc3; }
:deep(.hitl-generic-name) { font-size: 14px; color: #2c3e50; margin-bottom: 8px; }
:deep(.hitl-generic-name code) { font-size: 13px; background: #ede7f6; padding: 2px 8px; border-radius: 6px; }
:deep(.hitl-generic-hint) { font-size: 12px; color: #7f8c8d; line-height: 1.45; margin-bottom: 10px; }
:deep(.hitl-generic-args) {
  margin: 0 0 12px;
  font-size: 12px;
  line-height: 1.45;
  background: #f3f0fa;
  border: 1px solid #e0dbe8;
  border-radius: 8px;
  padding: 10px;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: ui-monospace, 'Cascadia Code', 'Courier New', monospace;
}
:deep(.hitl-generic-textarea) {
  width: 100%;
  box-sizing: border-box;
  padding: 9px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  font-size: 14px;
  font-family: inherit;
  outline: none;
  resize: vertical;
  min-height: 88px;
}
:deep(.hitl-generic-textarea:focus) { border-color: #8e7cc3; }
:deep(.hitl-header) { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
:deep(.hitl-icon) { font-size: 18px; }
:deep(.hitl-label) { font-size: 12px; color: #667eea; font-weight: 600; text-transform: uppercase; letter-spacing: .5px; }
:deep(.hitl-approve-card .hitl-label) { color: #e67e22; }
:deep(.hitl-clarify-card .hitl-label) { color: #1abc9c; }
:deep(.hitl-question) { font-size: 15px; color: #2c3e50; font-weight: 500; margin-bottom: 14px; line-height: 1.5; }
:deep(.hitl-body) { display: flex; flex-direction: column; gap: 10px; }
:deep(.hitl-answered) { font-size: 14px; color: #27ae60; font-weight: 500; padding: 6px 0; }

:deep(.option-list) { display: flex; flex-direction: column; gap: 8px; }
:deep(.option-item) { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 8px 12px; border-radius: 8px; border: 1px solid #e8ecf0; transition: background .15s, border-color .15s; }
:deep(.option-item:hover) { background: #f0f4ff; border-color: #667eea; }
:deep(.option-item input) { accent-color: #667eea; width: 15px; height: 15px; flex-shrink: 0; }
:deep(.option-item span) { font-size: 14px; color: #2c3e50; }
:deep(.hitl-text-input),
:deep(.hitl-datetime-input) { padding: 9px 12px; border: 1px solid #dcdfe6; border-radius: 8px; font-size: 14px; outline: none; width: 100%; transition: border-color .2s; box-sizing: border-box; }
:deep(.hitl-text-input:focus),
:deep(.hitl-datetime-input:focus) { border-color: #667eea; }
:deep(.hitl-text-area) { resize: vertical; font-family: inherit; line-height: 1.5; min-height: 42px; }
:deep(.hitl-form-field) { display: flex; flex-direction: column; gap: 6px; }
:deep(.hitl-form-label) { font-size: 13px; color: #34495e; font-weight: 500; display: flex; align-items: center; gap: 6px; }
:deep(.hitl-form-optional) { font-size: 12px; color: #95a5a6; font-weight: 400; }
:deep(.hitl-input-with-unit) { display: flex; align-items: center; gap: 8px; }
:deep(.hitl-input-with-unit .hitl-text-input) { flex: 1; }
:deep(.hitl-input-unit) { font-size: 13px; color: #7f8c8d; white-space: nowrap; }
:deep(.hitl-form-error) { font-size: 13px; color: #e74c3c; background: #fdecea; border-radius: 6px; padding: 6px 10px; }
:deep(.hitl-submit-btn) { align-self: flex-end; padding: 9px 24px; background: #667eea; color: white; border: none; border-radius: 8px; font-size: 14px; cursor: pointer; transition: background .2s; font-weight: 500; }
:deep(.hitl-submit-btn:hover) { background: #5a6fd6; }

:deep(.approve-action-name) { font-size: 16px; font-weight: 600; color: #2c3e50; margin-bottom: 6px; }
:deep(.approve-reason) { font-size: 13px; color: #7f8c8d; margin-bottom: 12px; }
:deep(.approve-payload) { background: #f8f9fa; border-radius: 8px; padding: 10px 12px; margin-bottom: 14px; display: flex; flex-direction: column; gap: 6px; }
:deep(.payload-row) { display: flex; gap: 10px; font-size: 13px; align-items: flex-start; }
:deep(.payload-key) { color: #7f8c8d; min-width: 80px; flex-shrink: 0; }
:deep(.payload-val) { color: #2c3e50; word-break: break-all; }
:deep(.approve-buttons) { display: flex; gap: 10px; }
:deep(.approve-btn) { flex: 1; padding: 10px; background: #27ae60; color: white; border: none; border-radius: 8px; font-size: 14px; font-weight: 500; cursor: pointer; transition: background .2s; }
:deep(.approve-btn:hover) { background: #229954; }
:deep(.reject-btn) { flex: 1; padding: 10px; background: #e74c3c; color: white; border: none; border-radius: 8px; font-size: 14px; font-weight: 500; cursor: pointer; transition: background .2s; }
:deep(.reject-btn:hover) { background: #c0392b; }

/* 输入区 */
.input-area { background: white; border-top: 1px solid #e8ecf0; padding: 12px 16px; flex-shrink: 0; }
.error-bar { display: flex; align-items: center; justify-content: space-between; background: #fee; border: 1px solid #f5c6cb; border-radius: 8px; padding: 8px 12px; margin-bottom: 10px; font-size: 13px; color: #e74c3c; }
.error-close { background: none; border: none; color: #e74c3c; cursor: pointer; font-size: 14px; }
.input-row { display: flex; gap: 10px; align-items: flex-end; }
.chat-input { flex: 1; padding: 10px 14px; border: 1px solid #dcdfe6; border-radius: 10px; font-size: 14px; font-family: inherit; resize: none; outline: none; max-height: 160px; overflow-y: auto; line-height: 1.5; transition: border-color .2s; box-sizing: border-box; }
.chat-input:focus { border-color: #667eea; }
.chat-input:disabled { background: #f5f7fa; cursor: not-allowed; }
.send-btn { padding: 10px 20px; background: #667eea; color: white; border: none; border-radius: 10px; font-size: 14px; font-weight: 500; cursor: pointer; white-space: nowrap; transition: background .2s; height: 42px; }
.send-btn:hover:not(:disabled) { background: #5a6fd6; }
.send-btn:disabled { background: #bdc3c7; cursor: not-allowed; }
.hitl-hint { margin-top: 8px; font-size: 13px; color: #f39c12; text-align: center; }
</style>
