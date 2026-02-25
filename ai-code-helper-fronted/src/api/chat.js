const API_BASE_URL = 'http://localhost:8081/api'

/**
 * 通过 SSE 方式调用聊天接口
 * @param {number} memoryId - 会话ID（范围：0 到 2,147,483,647，在 int 范围内）
 * @param {string} message - 用户消息
 * @param {Function} onMessage - 消息回调函数
 * @param {Function} onError - 错误回调函数
 * @param {Function} onComplete - 完成回调函数
 * @returns {EventSource} EventSource 实例
 */
export function chatStream(memoryId, message, onMessage, onError, onComplete) {
  // 确保 memoryId 是整数类型，并在 int 范围内（最大 2,147,483,647）
  let memoryIdInt = parseInt(memoryId, 10)
  if (isNaN(memoryIdInt)) {
    const error = new Error('无效的会话ID')
    if (onError) onError(error)
    return null
  }
  
  // 确保 memoryId 在 int 范围内（Java int 最大值：2,147,483,647）
  const MAX_INT = 2147483647
  if (memoryIdInt > MAX_INT) {
    // 如果超过最大值，使用模运算
    memoryIdInt = memoryIdInt % MAX_INT
    console.warn('memoryId 超过 int 范围，已自动调整:', memoryIdInt)
  }
  
  // 构建 URL，确保参数正确编码
  const url = `${API_BASE_URL}/ai/chat?memoryId=${memoryIdInt}&message=${encodeURIComponent(message)}`
  
  console.log('SSE 连接 URL:', url)
  console.log('参数 - memoryId:', memoryIdInt, 'message:', message)
  
  const eventSource = new EventSource(url)
  
  // 连接打开
  eventSource.onopen = () => {
    console.log('SSE 连接已建立')
  }
  
  // 接收消息
  eventSource.onmessage = (event) => {
    console.log('收到 SSE 消息:', event.data)
    if (event.data) {
      onMessage(event.data)
    }
  }
  
  // 错误处理
  eventSource.onerror = (error) => {
    console.error('SSE 连接错误:', error)
    console.error('EventSource readyState:', eventSource.readyState)
    
    // readyState: 0=CONNECTING, 1=OPEN, 2=CLOSED
    if (eventSource.readyState === EventSource.CLOSED) {
      console.error('SSE 连接已关闭')
      eventSource.close()
      if (onError) {
        onError(new Error('SSE 连接已关闭，可能是服务器错误或网络问题'))
      }
      if (onComplete) {
        onComplete()
      }
    } else if (eventSource.readyState === EventSource.CONNECTING) {
      console.warn('SSE 正在重新连接...')
    }
  }
  
  // 监听自定义事件（如果后端发送）
  eventSource.addEventListener('error', (event) => {
    console.error('收到错误事件:', event)
    if (onError) {
      onError(new Error(event.data || '服务器返回错误'))
    }
  })
  
  // 监听连接关闭事件
  eventSource.addEventListener('close', () => {
    console.log('收到关闭事件')
    eventSource.close()
    if (onComplete) {
      onComplete()
    }
  })
  
  return eventSource
}
