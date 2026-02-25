# MCP 配置错误修复指南

## 错误信息

```
Error creating bean with name 'mcpToolProvider' defined in class path resource [com/la/aicodehelper/ai/mcp/McpConfig.class]
Caused by: java.lang.IllegalStateException: Invalid content-type: application/json
at okhttp3.internal.sse.RealEventSource.processResponse(RealEventSource.kt:60)
```

## 问题分析

错误发生在 `McpConfig.mcpToolProvider` 方法中，当 langchain4j-mcp 客户端尝试通过 SSE 连接到 MCP 服务器时：
1. MCP 服务器返回的 Content-Type 是 `application/json`
2. 但 SSE 连接需要 `text/event-stream`
3. 导致 MCP 客户端初始化失败
4. 进而导致 `aiCodeHelperServiceFactory` Bean 创建失败（因为它依赖 `mcpToolProvider`）

## 解决方案

### 方案 1：修复 MCP 服务器配置（推荐）

如果 MCP 服务器是你自己部署的，需要确保 SSE 端点返回正确的 Content-Type。

#### 1.1 检查 MCP 服务器端点

确保 MCP 服务器的 SSE 端点正确配置：

```java
// MCP 服务器端示例（如果是 Spring Boot）
@RestController
@RequestMapping("/mcp")
public class McpServerController {
    
    @GetMapping(value = "/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> sse() {
        return Flux.interval(Duration.ofSeconds(1))
                .map(seq -> ServerSentEvent.<String>builder()
                        .data("data: " + seq)
                        .build());
    }
}
```

#### 1.2 检查 MCP 客户端配置

在 `McpConfig.java` 中，确保 MCP 服务器 URL 指向正确的 SSE 端点：

```java
@Configuration
public class McpConfig {
    
    @Bean
    public McpToolProvider mcpToolProvider() {
        // 确保 URL 指向正确的 SSE 端点
        // 例如：http://localhost:8080/mcp/sse（而不是 /mcp/api）
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl("http://your-mcp-server:port/sse-endpoint")  // 确保是 SSE 端点
                        .build())
                .build()
                .asToolProvider();
    }
}
```

### 方案 2：临时禁用 MCP（如果 MCP 不是必需的）

如果 MCP 功能不是必需的，可以临时禁用它：

#### 2.1 方法 A：使用条件注解

```java
@Configuration
public class McpConfig {
    
    // 使用 @ConditionalOnProperty 或 @Profile 来控制是否启用
    @Bean
    @ConditionalOnProperty(name = "mcp.enabled", havingValue = "true", matchIfMissing = false)
    public McpToolProvider mcpToolProvider() {
        // MCP 配置
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl("http://your-mcp-server:port/sse")
                        .build())
                .build()
                .asToolProvider();
    }
}
```

然后在 `application.properties` 或 `application.yml` 中：

```properties
# application.properties
mcp.enabled=false
```

```yaml
# application.yml
mcp:
  enabled: false
```

#### 2.2 方法 B：注释掉 MCP 相关代码

如果暂时不需要 MCP，可以直接注释掉：

```java
@Configuration
public class McpConfig {
    
    // 临时注释掉，等 MCP 服务器配置好后再启用
    /*
    @Bean
    public McpToolProvider mcpToolProvider() {
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl("http://your-mcp-server:port/sse")
                        .build())
                .build()
                .asToolProvider();
    }
    */
}
```

同时，需要修改 `AiCodeHelperServiceFactory`，使其不依赖 MCP：

```java
@Component
public class AiCodeHelperServiceFactory {
    
    // 如果 MCP 被禁用，这里可能不需要注入 mcpToolProvider
    // @Resource
    // private McpToolProvider mcpToolProvider;
    
    // 其他依赖...
}
```

### 方案 3：修复 MCP 服务器返回的 Content-Type

如果 MCP 服务器是第三方服务，可能需要：

1. **检查 MCP 服务器文档**：确认正确的 SSE 端点 URL
2. **使用代理或中间件**：在 Spring Boot 中创建一个代理，将请求转发到 MCP 服务器并修改响应头
3. **联系 MCP 服务器维护者**：如果是第三方服务，可能需要他们修复

### 方案 4：使用延迟初始化（如果 MCP 服务器启动较慢）

如果 MCP 服务器需要时间启动，可以使用延迟初始化：

```java
@Configuration
public class McpConfig {
    
    @Bean
    @Lazy  // 延迟初始化
    public McpToolProvider mcpToolProvider() {
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl("http://your-mcp-server:port/sse")
                        .build())
                .build()
                .asToolProvider();
    }
}
```

但这不能解决 Content-Type 错误，只能延迟错误发生的时间。

## 快速修复步骤

### 步骤 1：检查 MCP 配置

找到 `McpConfig.java` 文件，查看 MCP 服务器 URL 配置。

### 步骤 2：验证 MCP 服务器端点

使用 curl 测试 MCP 服务器的 SSE 端点：

```bash
curl -N "http://your-mcp-server:port/sse-endpoint"
```

检查响应头：
- ✅ 正确：`Content-Type: text/event-stream`
- ❌ 错误：`Content-Type: application/json`

### 步骤 3：选择修复方案

- **如果 MCP 是必需的**：修复 MCP 服务器配置（方案 1）
- **如果 MCP 不是必需的**：临时禁用 MCP（方案 2）
- **如果是第三方服务**：联系服务提供者或使用代理（方案 3）

### 步骤 4：修改代码

根据选择的方案修改 `McpConfig.java` 和相关的依赖注入代码。

## 完整的修复示例

### 示例 1：禁用 MCP（最简单）

```java
package com.la.aicodehelper.ai.mcp;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {
    
    @Bean
    @ConditionalOnProperty(name = "mcp.enabled", havingValue = "true", matchIfMissing = false)
    public McpToolProvider mcpToolProvider() {
        // 只有当 mcp.enabled=true 时才创建这个 Bean
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl("http://your-mcp-server:port/sse")
                        .build())
                .build()
                .asToolProvider();
    }
}
```

`application.properties`:
```properties
mcp.enabled=false
```

### 示例 2：修复 MCP 服务器 URL

```java
package com.la.aicodehelper.ai.mcp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {
    
    @Value("${mcp.server.url:http://localhost:8080/mcp/sse}")
    private String mcpServerUrl;
    
    @Bean
    public McpToolProvider mcpToolProvider() {
        // 确保 URL 指向正确的 SSE 端点
        return new DefaultMcpClient.Builder()
                .transport(HttpMcpTransport.builder()
                        .baseUrl(mcpServerUrl)  // 从配置文件读取
                        .build())
                .build()
                .asToolProvider();
    }
}
```

`application.properties`:
```properties
# 确保 URL 指向正确的 SSE 端点
mcp.server.url=http://localhost:8080/mcp/sse
```

## 验证修复

1. **重启后端服务**
2. **查看启动日志**：确认没有 MCP 相关的错误
3. **测试应用功能**：确保主要功能（聊天接口）正常工作

## 注意事项

1. **MCP 不是必需的**：如果聊天功能不依赖 MCP，可以安全地禁用它
2. **检查依赖关系**：确保 `AiCodeHelperServiceFactory` 不强制依赖 MCP
3. **配置文件**：使用配置文件管理 MCP 的启用/禁用，方便后续切换

## 如果问题仍然存在

1. **查看完整的 MCP 配置代码**：提供 `McpConfig.java` 的完整内容
2. **检查 MCP 服务器状态**：确认 MCP 服务器是否正常运行
3. **查看 MCP 服务器日志**：检查服务器端的错误信息
4. **测试 MCP 服务器端点**：使用 curl 或 Postman 直接测试
