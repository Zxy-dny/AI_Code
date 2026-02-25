# memoryId 类型错误修复指南

## 错误信息

```
Method parameter 'memoryId': Failed to convert value of type 'java.lang.String' to required type 'int'; 
For input string: "1769056093505"
```

## 问题分析

1. **前端生成的 memoryId**：`Date.now() + Math.floor(Math.random() * 1000)`
   - `Date.now()` 返回 13 位时间戳（例如：1769056093505）
   - 加上随机数后，数值更大

2. **Java int 类型限制**：
   - `int` 最大值：2,147,483,647
   - `long` 最大值：9,223,372,036,854,775,807
   - 时间戳 1769056093505 超过了 `int` 的范围

3. **解决方案**：将后端 `memoryId` 参数类型从 `int` 改为 `long`

## 修复步骤

### 步骤 1：修改 Controller

将 `AiController` 中的 `memoryId` 参数类型从 `int` 改为 `long`：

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
            @RequestParam long memoryId,  // ⚠️ 从 int 改为 long
            @RequestParam String message
    ) {
        return aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
    }
}
```

### 步骤 2：修改 Service 接口

将 `AiCodeHelperService` 接口中的 `memoryId` 参数类型改为 `long`：

```java
public interface AiCodeHelperService {
    Flux<String> chatStream(long memoryId, String message);  // ⚠️ 从 int 改为 long
}
```

### 步骤 3：修改 Service 实现

将 `AiCodeHelperServiceImpl` 中的 `memoryId` 参数类型改为 `long`：

```java
@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(long memoryId, String message) {  // ⚠️ 从 int 改为 long
        // 实现逻辑...
        return Flux.just("响应1", "响应2", "响应3");
    }
}
```

### 步骤 4：检查其他相关代码

检查所有使用 `memoryId` 的地方，确保类型一致：

- Repository 方法
- Entity 类
- 数据库字段类型（如果是 `INT`，可能需要改为 `BIGINT`）

## 完整的修改示例

### Controller（完整版）

```java
package com.la.aicodehelper.controller;

import com.la.aicodehelper.service.AiCodeHelperService;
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
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam long memoryId,  // ✅ 使用 long 类型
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

### Service 接口

```java
package com.la.aicodehelper.service;

import reactor.core.publisher.Flux;

public interface AiCodeHelperService {
    Flux<String> chatStream(long memoryId, String message);  // ✅ 使用 long 类型
}
```

### Service 实现

```java
package com.la.aicodehelper.service.impl;

import com.la.aicodehelper.service.AiCodeHelperService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(long memoryId, String message) {  // ✅ 使用 long 类型
        // 实现你的业务逻辑
        // memoryId 现在是 long 类型，可以存储更大的值
        return Flux.just("响应1", "响应2", "响应3");
    }
}
```

## 数据库相关（如果使用数据库）

如果 `memoryId` 存储在数据库中，可能需要修改数据库字段类型：

### MySQL

```sql
-- 如果原来是 INT，改为 BIGINT
ALTER TABLE your_table MODIFY COLUMN memory_id BIGINT;
```

### PostgreSQL

```sql
-- 如果原来是 INTEGER，改为 BIGINT
ALTER TABLE your_table ALTER COLUMN memory_id TYPE BIGINT;
```

## 验证修复

1. **重启后端服务**
2. **测试接口**：使用 curl 测试

```bash
curl -N "http://localhost:8081/api/ai/chat?memoryId=1769056093505&message=你好"
```

3. **检查前端**：在前端发送消息，确认不再报错

## 注意事项

1. **类型一致性**：确保所有使用 `memoryId` 的地方都改为 `long`
2. **数据库类型**：如果使用数据库，确保数据库字段类型也支持大整数
3. **前端代码**：前端代码不需要修改，已经正确传递数字类型

## 为什么使用 long？

- **时间戳范围**：13 位时间戳（毫秒）约为 9,223,372,036,854,775,807（long 的最大值）
- **未来兼容性**：使用 `long` 可以支持更大的 ID 值
- **Java 标准**：时间戳通常使用 `long` 类型存储

## 如果问题仍然存在

1. **检查所有相关代码**：确保所有 `memoryId` 参数都改为 `long`
2. **清理并重新编译**：
   ```bash
   mvn clean install
   # 或
   ./gradlew clean build
   ```
3. **查看完整错误日志**：确认是否还有其他类型不匹配的地方
