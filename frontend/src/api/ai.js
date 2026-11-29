const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

/**
 * AI 智能导购是 SSE 接口，且属于游客白名单，EventSource 不能带自定义 token 头也没关系。
 * 这里只负责拼出带编码参数的地址，事件处理在页面里用 EventSource 完成：
 *
 *   const es = new EventSource(buildAiChatUrl(question))
 *   es.onmessage = (event) => {
 *     const payload = JSON.parse(event.data)
 *     if (payload.type === 'content') { ... }
 *     if (payload.type === 'done') es.close()   // 必须主动关闭，否则会断线重连
 *     if (payload.type === 'error') { ...; es.close() }
 *   }
 */
export function buildAiChatUrl(message) {
  return `${BASE_URL}/ai/chat?message=${encodeURIComponent(message)}`
}
