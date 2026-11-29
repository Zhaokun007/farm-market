<script setup>
import { nextTick, onBeforeUnmount, reactive, ref } from 'vue'
import { useUserStore } from '@/store/user'
import { buildAiChatUrl } from '@/api/ai'

const userStore = useUserStore()

const suggestions = [
  '现在有什么当季水果推荐？',
  '第一次下单，怎么结算和付款？',
  '收到货有问题，怎么申请售后？',
  '我想把自家农产品卖出去，怎么入驻？'
]

const messages = ref([
  {
    role: 'assistant',
    content:
      '你好，我是助农集市的 AI 导购 / 客服。可以帮你推荐当季农产品、解答下单付款、配送与售后问题；农户朋友也可以问我入驻流程。',
    streaming: false,
    error: false
  }
])

const draft = ref('')
const streaming = ref(false)
const messagesRef = ref(null)
let eventSource = null

// 消息更新后滚动到底部。
function scrollToBottom() {
  nextTick(() => {
    const el = messagesRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

// 关闭当前 SSE 连接。
function closeStream() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
}

// 把后端错误信息转换成更友好的提示。
function normalizeError(message) {
  if (/未配置|api-key|API_KEY|apikey/i.test(message || '')) {
    return 'AI 客服暂未配置模型密钥（ai.api-key），配置后即可对话。你仍然可以浏览商品、在「我的订单」里申请售后。'
  }
  return message || 'AI 客服暂时不可用，请稍后再试。'
}

// 发送问题并通过 EventSource 接收流式回答。
function send() {
  const question = draft.value.trim()
  if (!question || streaming.value) return

  messages.value.push({ role: 'user', content: question, streaming: false, error: false })
  const reply = reactive({ role: 'assistant', content: '', streaming: true, error: false })
  messages.value.push(reply)
  draft.value = ''
  streaming.value = true
  scrollToBottom()

  let finished = false
  // 结束本次流式回答，保证只执行一次。
  const finish = () => {
    if (finished) return
    finished = true
    reply.streaming = false
    streaming.value = false
    closeStream()
  }

  eventSource = new EventSource(buildAiChatUrl(question))
  eventSource.onmessage = (event) => {
    let payload
    try {
      payload = JSON.parse(event.data)
    } catch (e) {
      return
    }

    if (payload.type === 'content') {
      reply.content += payload.content || ''
      scrollToBottom()
    } else if (payload.type === 'done') {
      if (!reply.content) reply.content = '（AI 没有返回内容，请换个问法试试）'
      finish()
    } else if (payload.type === 'error') {
      reply.error = true
      reply.content = normalizeError(payload.message)
      finish()
    }
  }

  eventSource.onerror = () => {
    if (!reply.content) {
      reply.error = true
      reply.content = 'AI 客服连接失败，请检查后端是否已启动后重试。'
    }
    finish()
  }
}

// 用户主动停止生成并关闭连接。
function stop() {
  if (!streaming.value) return
  const last = messages.value[messages.value.length - 1]
  if (last && last.role === 'assistant') {
    last.streaming = false
    if (!last.content) last.content = '（已停止生成）'
  }
  streaming.value = false
  closeStream()
}

// 点击建议问题时填入并直接发送。
function ask(question) {
  if (streaming.value) return
  draft.value = question
  send()
}

// 离开页面时关闭 SSE 连接，避免继续占用后端线程。
onBeforeUnmount(closeStream)
</script>

<template>
  <section class="app-container page ai-page">
    <header class="ai-page__head">
      <div>
        <h1 class="page-title">AI 智能导购 / 客服</h1>
        <p class="page-desc">
          根据你的需求推荐农产品，解答下单、配送、售后问题；游客也可以直接体验。
        </p>
      </div>
      <el-tag type="success" effect="plain" round>AI 实时对话</el-tag>
    </header>

    <div class="ai-layout">
      <section class="ai-chat">
        <div ref="messagesRef" class="ai-messages">
          <div
            v-for="(message, index) in messages"
            :key="index"
            class="ai-message"
            :class="`is-${message.role}`"
          >
            <span class="ai-avatar">
              {{ message.role === 'assistant' ? 'AI' : userStore.avatarText || '我' }}
            </span>
            <div class="ai-bubble" :class="{ 'is-error': message.error }">
              <p class="ai-bubble__text">{{ message.content }}</p>
              <span v-if="message.streaming" class="ai-typing" aria-label="正在输入">
                <i></i><i></i><i></i>
              </span>
            </div>
          </div>
        </div>

        <div v-if="messages.length <= 1" class="ai-suggest">
          <button
            v-for="question in suggestions"
            :key="question"
            type="button"
            class="ai-suggest__item"
            @click="ask(question)"
          >
            {{ question }}
          </button>
        </div>

        <div class="ai-input">
          <el-input
            v-model="draft"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            resize="none"
            :disabled="streaming"
            placeholder="问问 AI：有什么当季水果？怎么下单？售后怎么处理？"
            @keydown.enter.exact.prevent="send"
          />
          <div class="ai-input__actions">
            <span class="ai-input__hint">Enter 发送 · Shift+Enter 换行</span>
            <el-button v-if="streaming" @click="stop">停止</el-button>
            <el-button
              type="primary"
              :loading="streaming"
              :disabled="!draft.trim()"
              @click="send"
            >
              发送
            </el-button>
          </div>
        </div>
      </section>

      <aside class="ai-side">
        <div class="ai-side__card">
          <h3>我可以帮你</h3>
          <ul>
            <li>推荐当季果蔬、粮油、干货等产地好物</li>
            <li>说明下单、付款、配送与售后流程</li>
            <li>解答农户入驻与商品发布问题</li>
            <li>根据预算和口味给出搭配建议</li>
          </ul>
        </div>

        <div class="ai-side__card ai-side__card--tips">
          <h3>温馨提示</h3>
          <p>
            AI 回答仅供参考，商品价格、库存与活动以页面展示为准；
            需要售后请到「我的订单」提交申请。
          </p>
        </div>

        <router-link class="ai-side__link" to="/">← 去逛逛商品</router-link>
      </aside>
    </div>
  </section>
</template>

<style scoped lang="scss">
.ai-page__head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}

.ai-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 18px;
  align-items: start;
}

.ai-chat {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 18px;
}

.ai-messages {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 430px;
  padding: 20px;
  overflow-y: auto;
  background:
    radial-gradient(circle at 90% 0%, rgb(16 185 129 / 8%), transparent 45%),
    #fff;
}

.ai-message {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.ai-message.is-user {
  flex-direction: row-reverse;
}

.ai-avatar {
  display: grid;
  flex-shrink: 0;
  place-items: center;
  width: 34px;
  height: 34px;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #34d399, #059669);
  border-radius: 50%;
}

.ai-message.is-user .ai-avatar {
  background: #334155;
}

.ai-bubble {
  max-width: 74%;
  padding: 10px 14px;
  background-color: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 4px 14px 14px;
}

.ai-message.is-user .ai-bubble {
  color: #fff;
  background: linear-gradient(135deg, #10b981, #059669);
  border-color: transparent;
  border-radius: 14px 4px 14px 14px;
}

.ai-bubble.is-error {
  background-color: #fff7ed;
  border-color: #fed7aa;
}

.ai-bubble__text {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.8;
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-typing {
  display: inline-flex;
  gap: 3px;
  margin-top: 6px;
}

.ai-typing i {
  width: 6px;
  height: 6px;
  background-color: #10b981;
  border-radius: 50%;
  animation: ai-bounce 1s infinite ease-in-out;
}

.ai-typing i:nth-child(2) {
  animation-delay: 0.15s;
}

.ai-typing i:nth-child(3) {
  animation-delay: 0.3s;
}

@keyframes ai-bounce {
  0%,
  80%,
  100% {
    opacity: 0.35;
    transform: translateY(0);
  }

  40% {
    opacity: 1;
    transform: translateY(-3px);
  }
}

.ai-suggest {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 20px 12px;
}

.ai-suggest__item {
  padding: 6px 12px;
  font: inherit;
  font-size: 12.5px;
  color: #047857;
  cursor: pointer;
  background-color: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 999px;
  transition: all 0.18s;
}

.ai-suggest__item:hover {
  background-color: #dcfce7;
  border-color: #10b981;
}

.ai-input {
  padding: 14px 20px 16px;
  border-top: 1px solid var(--farm-border);
}

.ai-input__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  justify-content: flex-end;
  margin-top: 10px;
}

.ai-input__hint {
  margin-right: auto;
  font-size: 11.5px;
  color: #94a3b8;
}

.ai-side {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-side__card {
  padding: 16px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
}

.ai-side__card h3 {
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #065f46;
}

.ai-side__card ul {
  padding-left: 18px;
  margin: 0;
  font-size: 12.5px;
  line-height: 1.9;
  color: #64748b;
}

.ai-side__card li::marker {
  color: #10b981;
}

.ai-side__card p {
  font-size: 12.5px;
  line-height: 1.8;
  color: #64748b;
}

.ai-side__card--tips {
  background-color: #f0fdf4;
  border-color: #bbf7d0;
}

.ai-side__link {
  padding: 12px 16px;
  font-size: 13px;
  color: #047857;
  text-align: center;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 12px;
}

@media (width <= 960px) {
  .ai-layout {
    grid-template-columns: 1fr;
  }

  .ai-messages {
    height: 360px;
    padding: 14px;
  }

  .ai-suggest {
    padding: 0 14px 10px;
  }

  .ai-input {
    padding: 12px 14px 14px;
  }

  .ai-bubble {
    max-width: 82%;
  }
}
</style>
