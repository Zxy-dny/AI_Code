// ============================================
// 后端代码示例 - 推荐方案（不使用 Factory）
// ============================================
//
// ⚠️ 重要配置说明：
// 1. 必须使用 spring-boot-starter-webflux（不要用 spring-boot-starter-web）
// 2. Controller 方法必须设置 produces = MediaType.TEXT_EVENT_STREAM_VALUE
// 3. 返回类型必须是 Flux<ServerSentEvent<String>>
// 4. Service 方法返回 Flux<String>
//
// Maven 依赖：
// <dependency>
//     <groupId>org.springframework.boot</groupId>
//     <artifactId>spring-boot-starter-webflux</artifactId>
// </dependency>
//
// ============================================

// 1. Service 接口
package com.example.service;

import reactor.core.publisher.Flux;

public interface AiCodeHelperService {
    Flux<String> chatStream(long memoryId, String message);  // ⚠️ 使用 long 而不是 int
}

// 2. Service 实现类
package com.example.service.impl;

import com.example.service.AiCodeHelperService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class AiCodeHelperServiceImpl implements AiCodeHelperService {
    
    @Override
    public Flux<String> chatStream(long memoryId, String message) {  // ⚠️ 使用 long 而不是 int
        // 实现你的业务逻辑
        // 这里返回一个 Flux<String>，每个元素是一个数据块
        
        return Flux.just(
            "这是", 
            "一个", 
            "示例", 
            "响应"
        ).delayElements(java.time.Duration.ofMillis(500)); // 模拟流式输出
    }
}

// 3. Controller（推荐方案 - 直接注入 Service）
package com.example.controller;

import com.example.service.AiCodeHelperService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
@CrossOrigin(origins = "*") // 临时解决 CORS，生产环境建议使用配置类
public class AiController {
    
    // 方式1：构造函数注入（推荐）
    private final AiCodeHelperService aiCodeHelperService;
    
    public AiController(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    // 或者方式2：字段注入（不推荐，但也可以）
    // @Autowired
    // private AiCodeHelperService aiCodeHelperService;
    
    // ⚠️ 关键：必须设置 produces = MediaType.TEXT_EVENT_STREAM_VALUE
    // 否则会返回 application/json，导致 SSE 连接失败
    // ⚠️ 关键：必须设置 produces = MediaType.TEXT_EVENT_STREAM_VALUE
    // 否则会返回 application/json，导致 SSE 连接失败
    @GetMapping(
        value = "/chat", 
        produces = MediaType.TEXT_EVENT_STREAM_VALUE  // 这是关键！
    )
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam long memoryId,  // ⚠️ 使用 long 而不是 int（时间戳可能超过 int 范围）
            @RequestParam String message
    ) {
        // ⚠️ 添加心跳机制，防止 SSE 连接超时
        // 每 30 秒发送一次心跳（使用 comment，不会触发前端事件）
        Flux<ServerSentEvent<String>> heartbeat = Flux.interval(java.time.Duration.ofSeconds(30))
                .map(seq -> ServerSentEvent.<String>builder()
                        .comment("heartbeat-" + seq)  // comment 不会触发前端的 onmessage
                        .build());
        
        // 创建数据流
        Flux<ServerSentEvent<String>> dataStream = aiCodeHelperService.chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
        
        // 合并心跳和数据流，设置超时时间
        return Flux.merge(dataStream, heartbeat)
                .timeout(java.time.Duration.ofMinutes(10))  // 设置 10 分钟超时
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

// ============================================
// 如果需要使用 Factory 模式（不推荐）
// ============================================

// Factory 类（如果必须使用）
package com.example.factory;

import com.example.service.AiCodeHelperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AiCodeHelperServiceFactory {
    
    private final AiCodeHelperService aiCodeHelperService;
    
    // 使用构造函数注入，避免循环依赖
    public AiCodeHelperServiceFactory(AiCodeHelperService aiCodeHelperService) {
        this.aiCodeHelperService = aiCodeHelperService;
    }
    
    public AiCodeHelperService getService() {
        return aiCodeHelperService;
    }
}

// 使用 Factory 的 Controller（不推荐）
package com.example.controller;

import com.example.factory.AiCodeHelperServiceFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiControllerWithFactory {
    
    private final AiCodeHelperServiceFactory factory;
    
    public AiControllerWithFactory(AiCodeHelperServiceFactory factory) {
        this.factory = factory;
    }
    
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestParam long memoryId,  // ⚠️ 使用 long 而不是 int（时间戳可能超过 int 范围）
            @RequestParam String message
    ) {
        return factory.getService().chatStream(memoryId, message)
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
    }
}

// ============================================
// CORS 配置类（推荐）
// ============================================

package com.example.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {
    
    @Bean
    public CorsFilter corsFilter() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        
        // 允许所有源（生产环境建议指定具体域名）
        config.addAllowedOriginPattern("*");
        // 允许所有请求头
        config.addAllowedHeader("*");
        // 允许所有请求方法
        config.addAllowedMethod("*");
        // 允许携带凭证
        config.setAllowCredentials(true);
        // 预检请求的缓存时间
        config.setMaxAge(3600L);
        
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
