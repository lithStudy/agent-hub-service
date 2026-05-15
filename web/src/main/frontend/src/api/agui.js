/**
 * AG-UI 客户端工厂模块
 *
 * 使用官方 @ag-ui/client 的 HttpAgent：
 *  - 每次调用 runAgent() 将发送 agent.messages（完整历史），服务端需配置
 *    agentscope.agui.server-side-memory=false，由服务端从完整历史重建上下文。
 *  - HITL 流程：agent 挂起后，将工具结果消息 push 进 agent.messages 再次调用 runAgent()。
 *
 * 消息格式（@ag-ui/core Message）：
 *   { id, role: "user"|"assistant"|"tool"|"system", content, toolCallId?, toolCalls? }
 */
import { HttpAgent } from '@ag-ui/client'

const AGUI_BASE_URL = import.meta.env.VITE_AGUI_BASE_URL || ''

/**
 * 创建一个绑定到指定 agent 端点的 HttpAgent 实例。
 * 每次「新建对话」应创建新实例（threadId 和 messages 重置）。
 *
 * @param {string} [agentId='mainAgent']
 * @returns {HttpAgent}
 */
export function createAgent(agentId = 'mainAgent') {
  return new HttpAgent({
    url: `${AGUI_BASE_URL}/ai/agui/run/session/${agentId}`
  })
}
