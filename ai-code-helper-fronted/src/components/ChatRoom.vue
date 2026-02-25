<template>
  <div class="chat-room">
    <div class="chat-header">
      <h1>AI 编程小助手</h1>
      <p class="session-id">会话ID: {{ memoryId }}</p>
    </div>
    
    <div class="chat-messages" ref="messagesContainer">
      <div
        v-for="(msg, index) in messages"
        :key="index"
        :class="['message', msg.type]"
      >
        <div class="message-avatar">
          <span v-if="msg.type === 'user'">👤</span>
          <span v-else>🤖</span>
        </div>
        <div class="message-content">
          <div class="message-text" v-html="formatMessage(msg.content)"></div>
          <div class="message-time">{{ formatTime(msg.time) }}</div>
        </div>
      </div>
      
      <div v-if="isLoading" class="message ai">
        <div class="message-avatar">
          <span>🤖</span>
        </div>
        <div class="message-content">
          <div class="typing-indicator">
            <span></span>
            <span></span>
            <span></span>
          </div>
        </div>
      </div>
    </div>
    
    <div class="chat-input-container">
      <div class="chat-input-wrapper">
        <textarea
          v-model="inputMessage"
          @keydown.enter.exact.prevent="sendMessage"
          @keydown.shift.enter.exact="newLine"
          placeholder="输入您的问题... (Enter发送, Shift+Enter换行)"
          class="chat-input"
          rows="1"
          ref="inputRef"
        ></textarea>
        <button
          @click="sendMessage"
          :disabled="!inputMessage.trim() || isLoading"
          class="send-button"
        >
          发送
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, nextTick, onMounted, onUnmounted } from 'vue'
import { chatStream } from '../api/chat'

// 生成唯一的会话ID
// 确保在 int 范围内（最大 2,147,483,647）
function generateMemoryId() {
  // 方案：使用秒级时间戳的后7位 + 随机数
  // int 最大值：2,147,483,647（10位数字）
  const seconds = Math.floor(Date.now() / 1000)  // 秒级时间戳（约10位）
  // 取后7位数字（最大 9,999,999），确保组合后不会超过 int 范围
  const last7Digits = seconds % 10000000  // 后7位，最大 9,999,999
  const random = Math.floor(Math.random() * 1000)  // 0-999 的随机数
  // 组合：后7位 * 1000 + 随机数，最大约为 9,999,999,999（在 int 范围内）
  // 例如：9,999,999 * 1000 + 999 = 9,999,999,999 < 2,147,483,647 ✅
  const memoryId = last7Digits * 1000 + random
  // 双重保险：确保不超过 int 最大值
  return Math.min(memoryId, 2147483647)
}


const memoryId = ref(generateMemoryId())
const messages = reactive([])
const inputMessage = ref('')
const isLoading = ref(false)
const messagesContainer = ref(null)
const inputRef = ref(null)
let currentEventSource = null

// 格式化消息内容（支持换行）
function formatMessage(content) {
  if (!content) return ''
  return content
    .replace(/\n/g, '<br>')
    .replace(/ /g, '&nbsp;')
}

// 格式化时间
function formatTime(timestamp) {
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', { 
    hour: '2-digit', 
    minute: '2-digit' 
  })
}

// 滚动到底部
function scrollToBottom() {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 发送消息
function sendMessage() {
  const message = inputMessage.value.trim()
  if (!message || isLoading.value) return
  
  // 添加用户消息
  messages.push({
    type: 'user',
    content: message,
    time: Date.now()
  })
  
  scrollToBottom()
  
  // 清空输入框
  const userMessage = message
  inputMessage.value = ''
  isLoading.value = true
  
  // 创建 AI 消息占位符
  const aiMessageIndex = messages.length
  messages.push({
    type: 'ai',
    content: '',
    time: Date.now()
  })
  
  // 关闭之前的连接
  if (currentEventSource) {
    currentEventSource.close()
  }
  
  // 通过 SSE 发送消息
  try {
    currentEventSource = chatStream(
      memoryId.value,
      userMessage,
      (chunk) => {
        // 实时更新 AI 消息内容
        if (messages[aiMessageIndex]) {
          messages[aiMessageIndex].content += chunk
          scrollToBottom()
        }
      },
      (error) => {
        console.error('发送消息失败:', error)
        if (messages[aiMessageIndex]) {
          const errorMsg = error?.message || '抱歉，发送消息时出现错误，请稍后重试。'
          messages[aiMessageIndex].content = errorMsg
        }
        isLoading.value = false
      },
      () => {
        isLoading.value = false
        currentEventSource = null
      }
    )
  } catch (error) {
    console.error('创建 SSE 连接失败:', error)
    if (messages[aiMessageIndex]) {
      messages[aiMessageIndex].content = '无法建立连接，请检查后端服务是否正常运行。'
    }
    isLoading.value = false
  }
}

// Shift+Enter 换行
function newLine() {
  // 默认行为就是换行，不需要特殊处理
}

// 组件卸载时关闭连接
onUnmounted(() => {
  if (currentEventSource) {
    currentEventSource.close()
  }
})

// 自动聚焦输入框
onMounted(() => {
  if (inputRef.value) {
    inputRef.value.focus()
  }
})
</script>

<style scoped>
.chat-room {
  width: 100%;
  max-width: 1200px;
  height: 100vh;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  background: #ffffff;
  box-shadow: 0 0 20px rgba(0, 0, 0, 0.1);
}

.chat-header {
  padding: 20px 30px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
}

.chat-header h1 {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 5px;
}

.session-id {
  font-size: 12px;
  opacity: 0.9;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 30px;
  background: #f5f5f5;
}

.message {
  display: flex;
  margin-bottom: 20px;
  animation: fadeIn 0.3s ease-in;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  margin: 0 10px;
}

.message.user .message-avatar {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.message.ai .message-avatar {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.message-content {
  max-width: 70%;
  display: flex;
  flex-direction: column;
}

.message.user .message-content {
  align-items: flex-end;
}

.message.ai .message-content {
  align-items: flex-start;
}

.message-text {
  padding: 12px 16px;
  border-radius: 18px;
  word-wrap: break-word;
  line-height: 1.5;
}

.message.user .message-text {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-bottom-right-radius: 4px;
}

.message.ai .message-text {
  background: white;
  color: #333;
  border-bottom-left-radius: 4px;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1);
}

.message-time {
  font-size: 11px;
  color: #999;
  margin-top: 5px;
  padding: 0 5px;
}

.typing-indicator {
  display: flex;
  gap: 5px;
  padding: 12px 16px;
  background: white;
  border-radius: 18px;
  border-bottom-left-radius: 4px;
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.1);
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #999;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.7;
  }
  30% {
    transform: translateY(-10px);
    opacity: 1;
  }
}

.chat-input-container {
  padding: 20px 30px;
  background: white;
  border-top: 1px solid #e0e0e0;
}

.chat-input-wrapper {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}

.chat-input {
  flex: 1;
  padding: 12px 16px;
  border: 2px solid #e0e0e0;
  border-radius: 24px;
  font-size: 14px;
  font-family: inherit;
  resize: none;
  outline: none;
  transition: border-color 0.3s;
  max-height: 120px;
  overflow-y: auto;
}

.chat-input:focus {
  border-color: #667eea;
}

.send-button {
  padding: 12px 30px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 24px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
  white-space: nowrap;
}

.send-button:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.send-button:active:not(:disabled) {
  transform: translateY(0);
}

.send-button:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

/* 滚动条样式 */
.chat-messages::-webkit-scrollbar {
  width: 6px;
}

.chat-messages::-webkit-scrollbar-track {
  background: #f1f1f1;
}

.chat-messages::-webkit-scrollbar-thumb {
  background: #888;
  border-radius: 3px;
}

.chat-messages::-webkit-scrollbar-thumb:hover {
  background: #555;
}
</style>
