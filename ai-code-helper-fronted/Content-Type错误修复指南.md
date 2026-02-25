# Content-Type 错误修复指南

## 错误信息
```
Invalid content-type: application/json
```

## 问题分析

这个错误表示后端返回的 Content-Type 是 `application/json`，但 SSE（Server-Sent Events）需要 `text/event-stream`。

**根本原因**：
1. Controller 方法没有正确设置 `produces` 属性
2. 使用了 Spring MVC 而不是 WebFlux（SSE 需要响应式编程）
3. 项目同时引入了 Spring MVC 和 WebFlux，导致冲突
4. 有拦截器或过滤器修改了响应头

## 解决方案

### 方案 1：确保使用 WebFlux 并正确配置（推荐）

#### 1.1 检查依赖

确保使用 **WebFlux** 而不是传统的 Spring MVC：

**Maven (pom.xml)**
```xml
<!-- 使用 WebFlux（响应式） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- 不要同时引入 spring-boot-starter-web（会冲突） -->
<!-- 
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
-->
```

**Gradle (build.gradle)**
```gradle
// 使用 WebFlux（响应式）
implementation 'org.springframework.boot:spring-boot-starter-webflux'

// 不要同时引入 spring-boot-starter-web（会冲突）
// implementation 'org.springframework.boot:spring-boot-starter-web'
```

#### 1.2 正确的 Controller 配置

```java
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    // 关键：必须设置 produces = MediaType.TEXT_EVENT_STREAM_VALUE
    @GetMapping(
        value = "/chat", 
        produces = MediaType.TEXT_EVENT_STREAM_VALUE  // 这是关键！
    )
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam int memoryId, 
            @RequestParam String message
    ) {
        return aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build())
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

### 方案 2：如果必须使用 Spring MVC（不推荐，但可行）

如果项目必须使用 Spring MVC，需要使用 `SseEmitter`：

```java
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/ai")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(
            @RequestParam int memoryId, 
            @RequestParam String message
    ) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        
        executor.execute(() -> {
            try {
                aiCodeHelperService.chatStream(memoryId, message)
                    .subscribe(
                        chunk -> {
                            try {
                                emitter.send(SseEmitter.event()
                                    .data(chunk));
                            } catch (IOException e) {
                                emitter.completeWithError(e);
                            }
                        },
                        error -> emitter.completeWithError(error),
                        () -> emitter.complete()
                    );
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        });
        
        return emitter;
    }
}
```

**注意**：这种方式需要将 `Flux<String>` 转换为 `SseEmitter`，比较复杂。**强烈建议使用 WebFlux**。

### 方案 3：检查并移除冲突的依赖

如果项目同时引入了 Spring MVC 和 WebFlux，会导致冲突：

```xml
<!-- 检查 pom.xml，确保只使用其中一个 -->

<!-- 方案 A：使用 WebFlux（推荐用于 SSE） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- 方案 B：使用 Spring MVC（需要改用 SseEmitter） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
```

### 方案 4：添加响应头配置（如果方案1不行）

如果设置了 `produces` 仍然不行，可以显式设置响应头：

```java
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam int memoryId, 
            @RequestParam String message,
            @RequestHeader HttpHeaders headers
    ) {
        return aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build())
                .doOnSubscribe(subscription -> {
                    // 确保响应头正确
                    System.out.println("SSE 流开始，Content-Type 应该是 text/event-stream");
                });
    }
}
```

### 方案 5：检查拦截器和过滤器

如果有全局拦截器或过滤器，确保它们不会修改 SSE 接口的响应头：

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void postHandle(HttpServletRequest request, 
                                 HttpServletResponse response, 
                                 Object handler, 
                                 ModelAndView modelAndView) {
                // 如果是 SSE 接口，不要修改 Content-Type
                if (request.getRequestURI().contains("/chat")) {
                    // 不要设置 response.setContentType("application/json")
                }
            }
        });
    }
}
```

## 完整的正确配置示例

### 1. pom.xml（Maven）

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>2.7.0</version>
    </parent>
    
    <dependencies>
        <!-- WebFlux（响应式，支持 SSE） -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webflux</artifactId>
        </dependency>
        
        <!-- 其他依赖... -->
    </dependencies>
</project>
```

### 2. Controller（完整示例）

```java
package com.example.controller;

import com.example.service.AiCodeHelperService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
@CrossOrigin(origins = "*")
public class AiController {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    @GetMapping(
        value = "/chat", 
        produces = MediaType.TEXT_EVENT_STREAM_VALUE  // 关键！
    )
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam int memoryId, 
            @RequestParam String message
    ) {
        return aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build())
                .onErrorResume(error -> {
                    return Flux.just(
                        ServerSentEvent.<String>builder()
                            .data("错误: " + error.getMessage())
                            .build()
                    );
                });
    }
}
```

### 3. Service 实现

```java
package com.example.service.impl;

import com.example.service.AiCodeHelperService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import java.time.Duration;

@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(int memoryId, String message) {
        // 示例：返回流式数据
        return Flux.just("这是", "一个", "示例", "响应")
                .delayElements(Duration.ofMillis(500));
    }
}
```

## 验证方法

### 1. 使用 curl 测试

```bash
curl -N "http://localhost:8081/api/ai/chat?memoryId=123&message=你好"
```

如果返回的 Content-Type 是 `text/event-stream`，说明配置正确。

### 2. 检查响应头

在浏览器开发者工具的 Network 标签中，查看 `/api/ai/chat` 请求的响应头：
- ✅ 正确：`Content-Type: text/event-stream`
- ❌ 错误：`Content-Type: application/json`

### 3. 查看后端日志

启动后端时，查看是否有关于 Content-Type 的警告或错误。

## 常见错误排查

1. **错误**：`Invalid content-type: application/json`
   - **原因**：没有设置 `produces = MediaType.TEXT_EVENT_STREAM_VALUE`
   - **解决**：在 `@GetMapping` 中添加 `produces` 属性

2. **错误**：`No qualifying bean of type 'ReactiveWebServerFactory'`
   - **原因**：同时引入了 Spring MVC 和 WebFlux
   - **解决**：移除 `spring-boot-starter-web`，只保留 `spring-boot-starter-webflux`

3. **错误**：SSE 连接建立但收不到数据
   - **原因**：Service 返回的不是 `Flux<String>`
   - **解决**：确保 Service 方法返回 `Flux<String>`

## 总结

**关键点**：
1. ✅ 使用 `spring-boot-starter-webflux`（不要用 `spring-boot-starter-web`）
2. ✅ Controller 方法必须设置 `produces = MediaType.TEXT_EVENT_STREAM_VALUE`
3. ✅ 返回类型必须是 `Flux<ServerSentEvent<String>>`
4. ✅ Service 方法返回 `Flux<String>`

按照以上步骤配置，应该可以解决 Content-Type 错误。
