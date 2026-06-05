<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { api } from '../api/request'

const props = defineProps({
  productId: { type: Number, required: true },
  productName: { type: String, default: '' }
})

const messages = ref([])
const input = ref('')
const sending = ref(false)
const chatBody = ref(null)

const sessionId = crypto.randomUUID ? crypto.randomUUID().replace(/-/g, '').slice(0, 12) : Date.now().toString(36)

onMounted(() => {
  const name = props.productName || '该产品'
  messages.value.push({
    role: 'assistant',
    content: `你好！我是「${name}」的AI助手，有什么可以帮您的？\n\n您可以问我：产地、口感、价格、适用场景、产地故事等问题。`
  })
})

async function send() {
  const q = input.value.trim()
  if (!q || sending.value) return

  messages.value.push({ role: 'user', content: q })
  input.value = ''
  sending.value = true

  // Add placeholder for streaming feel
  messages.value.push({ role: 'assistant', content: '', pending: true })
  await scrollToBottom()

  try {
    const res = await api.qaAsk(props.productId, q, sessionId)
    // Replace pending message
    messages.value.pop()
    messages.value.push({ role: 'assistant', content: res.answer })
  } catch {
    messages.value.pop()
    messages.value.push({ role: 'assistant', content: '抱歉，暂时无法回复，请稍后再试。' })
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}

async function scrollToBottom() {
  await nextTick()
  if (chatBody.value) {
    chatBody.value.scrollTop = chatBody.value.scrollHeight
  }
}
</script>

<template>
  <div class="product-chat">
    <h3 class="chat-title">AI 智能问答</h3>
    <div class="chat-body" ref="chatBody">
      <div v-for="(m, i) in messages" :key="i" :class="['chat-bubble', m.role]">
        <div class="bubble-avatar">{{ m.role === 'user' ? '我' : 'AI' }}</div>
        <div class="bubble-content">
          <div v-if="m.pending" class="typing"><span></span><span></span><span></span></div>
          <div v-else class="bubble-text">{{ m.content }}</div>
        </div>
      </div>
    </div>
    <div class="chat-input-row">
      <input
        v-model="input"
        class="chat-input"
        placeholder="输入问题，按 Enter 发送…"
        :disabled="sending"
        @keydown="onKeydown"
      />
      <button class="btn btn-accent chat-send" :disabled="sending || !input.trim()" @click="send">发送</button>
    </div>
  </div>
</template>

<style scoped>
.product-chat {
  margin-top: 32px;
  border: 1px solid var(--border-card);
  border-radius: var(--radius-md);
  background: var(--bg-card);
  overflow: hidden;
}
.chat-title {
  font-size: 1rem;
  font-weight: 700;
  color: var(--text-primary);
  padding: 16px 20px 12px;
  border-bottom: 1px solid var(--border-card);
  margin: 0;
}
.chat-body {
  max-height: 400px;
  overflow-y: auto;
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.chat-bubble {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.chat-bubble.user {
  flex-direction: row-reverse;
}
.bubble-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: .75rem;
  font-weight: 700;
  flex-shrink: 0;
}
.chat-bubble.assistant .bubble-avatar {
  background: var(--color-primary-light);
  color: var(--color-primary-dark);
}
.chat-bubble.user .bubble-avatar {
  background: var(--color-accent);
  color: #fff;
}
.bubble-content {
  max-width: 75%;
}
.bubble-text {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: .88rem;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}
.chat-bubble.assistant .bubble-text {
  background: var(--bg-page);
  color: var(--text-primary);
  border-top-left-radius: 4px;
}
.chat-bubble.user .bubble-text {
  background: var(--color-primary);
  color: #fff;
  border-top-right-radius: 4px;
}
.typing {
  display: flex;
  gap: 5px;
  padding: 14px 16px;
  background: var(--bg-page);
  border-radius: 12px;
  border-top-left-radius: 4px;
}
.typing span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary);
  animation: bounce 1.4s infinite ease-in-out both;
}
.typing span:nth-child(1) { animation-delay: -0.32s; }
.typing span:nth-child(2) { animation-delay: -0.16s; }
.typing span:nth-child(3) { animation-delay: 0s; }
@keyframes bounce {
  0%, 80%, 100% { transform: scale(0); opacity: .4; }
  40% { transform: scale(1); opacity: 1; }
}
.chat-input-row {
  display: flex;
  gap: 10px;
  padding: 12px 20px 16px;
  border-top: 1px solid var(--border-card);
}
.chat-input {
  flex: 1;
  padding: 10px 14px;
  border: 1px solid var(--border-card);
  border-radius: 20px;
  font-size: .88rem;
  outline: none;
  font-family: var(--font-body);
  background: var(--bg-page);
  color: var(--text-primary);
}
.chat-input:focus {
  border-color: var(--color-primary);
}
.chat-send {
  border-radius: 20px;
  padding: 10px 20px;
  font-size: .88rem;
}
</style>
