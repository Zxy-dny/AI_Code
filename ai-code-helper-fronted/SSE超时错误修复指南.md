# SSE 超时错误修复指南

## 错误信息

```
java.net.SocketTimeoutException: timeout
at okhttp3.internal.http2.Http2Stream$StreamTimeout.newTimeoutException
at okhttp3.internal.sse.RealEventSource.processResponse
```

## 问题分析

SSE 连接超时通常是因为：
1. **后端没有及时发送数据**：SSE 连接建立后，如果长时间没有数据发送，连接会被超时关闭
2. **缺少心跳机制**：需要在没有实际数据时定期发送心跳/keepalive 数据
3. **超时时间设置太短**：默认超时时间可能不够

## 解决方案

### 方案 1：后端添加心跳机制（推荐）

在后端 SSE 流中添加定期心跳，保持连接活跃：

```java
@RestController
@RequestMapping("/ai")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam long memoryId, 
            @RequestParam String message
    ) {
        // 创建心跳流，每 30 秒发送一次心跳
        Flux<ServerSentEvent<String>> heartbeat = Flux.interval(Duration.ofSeconds(30))
                .map(seq -> ServerSentEvent.<String>builder()
                        .comment("heartbeat")  // 使用 comment 而不是 data，避免触发前端事件
                        .build());
        
        // 创建数据流
        Flux<ServerSentEvent<String>> dataStream = aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
        
        // 合并心跳和数据流，设置超时时间
        return Flux.merge(dataStream, heartbeat)
                .timeout(Duration.ofMinutes(10))  // 设置 10 分钟超时
                .onErrorResume(error -> {
                    // 错误处理
                    return Flux.just(
                        ServerSentEvent.<String>builder()
                            .data("错误: " + error.getMessage())
                            .build()
                    );
                });
    }
}
```

### 方案 2：在 Service 层添加心跳

如果数据流可能长时间没有数据，在 Service 层添加心跳：

```java
@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(long memoryId, String message) {
        // 创建心跳流
        Flux<String> heartbeat = Flux.interval(Duration.ofSeconds(30))
                .map(seq -> "\n")  // 发送空行作为心跳
        
        // 创建数据流
        Flux<String> dataStream = Flux.just("响应1", "响应2", "响应3")
                .delayElements(Duration.ofMillis(500));
        
        // 合并心跳和数据流
        return Flux.merge(dataStream, heartbeat)
                .filter(data -> !data.equals("\n") || data.length() > 0);  // 过滤心跳数据
    }
}
```

### 方案 3：使用 bufferTimeout 确保定期发送

如果数据流很慢，可以使用 `bufferTimeout` 确保定期发送：

```java
@GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> chat(
        @RequestParam long memoryId, 
        @RequestParam String message
) {
    return aiCodeHelperService.chatStream(memoryId, message)
            .bufferTimeout(10, Duration.ofSeconds(5))  // 每 5 秒或累积 10 个元素时发送
            .flatMap(chunks -> {
                if (chunks.isEmpty()) {
                    // 如果缓冲区为空，发送心跳
                    return Flux.just(ServerSentEvent.<String>builder()
                            .comment("heartbeat")
                            .build());
                } else {
                    // 发送累积的数据
                    return Flux.fromIterable(chunks)
                            .map(chunk -> ServerSentEvent.<String>builder()
                                    .data(chunk)
                                    .build());
                }
            })
            .timeout(Duration.ofMinutes(10));
}
```

### 方案 4：配置 Spring Boot 超时设置

在 `application.properties` 或 `application.yml` 中配置超时：

```properties
# application.properties
spring.mvc.async.request-timeout=600000  # 10 分钟（毫秒）
server.http2.connection-timeout=600000
```

```yaml
# application.yml
spring:
  mvc:
    async:
      request-timeout: 600000  # 10 分钟（毫秒）
server:
  http2:
    connection-timeout: 600000
```

## 完整的推荐实现

### Controller（完整版，包含心跳）

```java
package com.la.aicodehelper.controller;

import com.la.aicodehelper.service.AiCodeHelperService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import java.time.Duration;

@RestController
@RequestMapping("/ai")
@CrossOrigin(origins = "*")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam long memoryId, 
            @RequestParam String message
    ) {
        // 创建心跳流，每 30 秒发送一次心跳（使用 comment，不会触发前端事件）
        Flux<ServerSentEvent<String>> heartbeat = Flux.interval(Duration.ofSeconds(30))
                .map(seq -> ServerSentEvent.<String>builder()
                        .comment("heartbeat-" + seq)  // comment 不会触发 onmessage
                        .build())
                .doOnNext(event -> {
                    // 可选：记录心跳日志
                    // log.debug("发送心跳: {}", event.comment());
                });
        
        // 创建数据流
        Flux<ServerSentEvent<String>> dataStream = aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build())
                .doOnComplete(() -> {
                    // 数据流完成
                    // log.info("数据流完成");
                });
        
        // 合并心跳和数据流
        return Flux.merge(dataStream, heartbeat)
                .timeout(Duration.ofMinutes(10))  // 设置 10 分钟超时
                .onErrorResume(error -> {
                    // 错误处理
                    // log.error("SSE 流错误", error);
                    return Flux.just(
                        ServerSentEvent.<String>builder()
                            .data("错误: " + error.getMessage())
                            .build()
                    );
                })
                .doOnCancel(() -> {
                    // 连接取消时的处理
                    // log.info("SSE 连接已取消");
                });
    }
}
```

### Service 实现（确保及时发送数据）

```java
@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(long memoryId, String message) {
        // 实现你的业务逻辑
        // 确保数据流不会长时间中断
        
        // 示例：模拟流式输出
        return Flux.just("这是", "一个", "示例", "响应")
                .delayElements(Duration.ofMillis(500))  // 每 500ms 发送一个数据块
                .doOnNext(chunk -> {
                    // 确保数据及时发送
                });
    }
}
```

## 前端处理（可选）

前端可以监听心跳，但通常不需要特殊处理（因为使用 comment 不会触发事件）：

```javascript
// 在 src/api/chat.js 中，如果需要监听心跳
eventSource.addEventListener('heartbeat', (event) => {
  console.log('收到心跳:', event.data)
})
```

## 验证修复

1. **重启后端服务**
2. **测试接口**：发送一条消息，观察是否还会超时
3. **检查日志**：查看是否有心跳发送的日志
4. **长时间测试**：让连接保持一段时间，确认不会超时

## 常见问题

### Q: 心跳频率应该设置多少？

A: 建议 30 秒到 60 秒。太频繁会增加服务器负担，太慢可能无法及时检测到连接问题。

### Q: 使用 comment 还是 data 发送心跳？

A: 推荐使用 `comment`，因为：
- `comment` 不会触发前端的 `onmessage` 事件
- 只是保持连接活跃，不干扰业务逻辑
- 前端不需要特殊处理

### Q: 超时时间设置多长？

A: 建议 5-10 分钟，根据实际业务需求调整。如果 AI 响应时间可能很长，可以设置更长。

## 如果问题仍然存在

1. **检查网络**：确认网络连接稳定
2. **检查代理/防火墙**：确认没有中间件超时设置
3. **查看完整日志**：检查是否有其他错误
4. **测试简单 SSE**：先测试一个简单的 SSE 端点，确认基础功能正常
