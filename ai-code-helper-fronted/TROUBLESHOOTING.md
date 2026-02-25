# 问题排查指南

## 常见后端错误及解决方案

### 1. CORS 跨域错误

**错误现象：**
- 浏览器控制台显示 CORS 相关错误
- SSE 连接无法建立

**解决方案：**
在后端 SpringBoot 项目中添加 CORS 配置：

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
```

或者使用 `@CrossOrigin` 注解：

```java
@RestController
@RequestMapping("/ai")
@CrossOrigin(origins = "http://localhost:3000")
public class AiController {
    // ...
}
```

### 2. SSE 响应头配置问题

**错误现象：**
- SSE 连接建立但无法接收数据
- 浏览器控制台显示连接错误

**解决方案：**
确保后端返回正确的 SSE 响应头：

```java
@GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> chat(int memoryId, String message) {
    return aiCodeHelperService.chatStream(memoryId, message)
            .map(chunk -> ServerSentEvent.<String>builder()
                    .data(chunk)
                    .build())
            .doOnComplete(() -> log.info("SSE 流完成"))
            .doOnError(error -> log.error("SSE 流错误", error));
}
```

### 3. 参数接收问题

**错误现象：**
- 后端报错参数为 null 或类型不匹配

**检查点：**
- 确保 `memoryId` 是整数类型
- 确保 `message` 参数正确接收
- 检查 URL 编码是否正确

**解决方案：**
如果参数接收有问题，可以尝试使用 `@RequestParam` 明确指定：

```java
@GetMapping("/chat")
public Flux<ServerSentEvent<String>> chat(
    @RequestParam int memoryId, 
    @RequestParam String message
) {
    // ...
}
```

### 4. 连接超时问题

**错误现象：**
- SSE 连接建立后很快断开
- 长时间无响应

**解决方案：**
在后端配置超时时间：

```java
@GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> chat(int memoryId, String message) {
    return aiCodeHelperService.chatStream(memoryId, message)
            .timeout(Duration.ofMinutes(5)) // 设置超时时间
            .map(chunk -> ServerSentEvent.<String>builder()
                    .data(chunk)
                    .build());
}
```

## 前端调试方法

1. **打开浏览器开发者工具**（F12）
2. **查看 Console 标签**：检查是否有错误日志
3. **查看 Network 标签**：
   - 找到 `/api/ai/chat` 请求
   - 检查请求状态码
   - 查看响应头是否包含 `Content-Type: text/event-stream`
4. **检查 EventSource 状态**：
   - 在 Console 中输入：`eventSource.readyState`
   - 0 = CONNECTING（连接中）
   - 1 = OPEN（已打开）
   - 2 = CLOSED（已关闭）

## 测试后端接口

可以使用以下命令测试后端接口是否正常：

```bash
curl "http://localhost:8081/api/ai/chat?memoryId=123&message=你好"
```

如果接口正常，应该能看到流式数据输出。

## 联系支持

如果以上方法都无法解决问题，请提供：
1. 完整的后端错误堆栈信息
2. 浏览器控制台的错误信息
3. Network 标签中的请求详情
