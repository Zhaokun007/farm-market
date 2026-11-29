package com.example.farm.config;

import cn.hutool.core.util.StrUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import javax.annotation.Resource;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI 智能导购相关 Bean：
 * 1. 专用 WebClient：统一 JSON 请求头，配置了 api-key 时带上 Bearer 鉴权；
 * 2. 专用线程池：SseEmitter 的流式读取放在独立线程，避免阻塞 Tomcat 工作线程。
 *
 * <p>项目同时引入了 webflux 依赖，但仅用于 WebClient；应用启动仍为 Servlet(MVC) 模式，
 * 见 application.yml 的 {@code spring.main.web-application-type}。</p>
 */
@Configuration
public class AiConfig {

    private static final int AI_THREAD_POOL_SIZE = 4;

    @Resource
    private AiProperties aiProperties;

    /** 构建调用大模型的 WebClient；配置了 api-key 时自动追加 Bearer 鉴权头。 */
    @Bean
    public WebClient aiWebClient() {
        WebClient.Builder builder = WebClient.builder()
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        String apiKey = StrUtil.trim(aiProperties.getApiKey());
        if (StrUtil.isNotBlank(apiKey)) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
        }
        return builder.build();
    }

    /**
     * 流式对话线程池：固定 4 个线程，线程名带 ai-chat 前缀便于排查日志。
     */
    @Bean(name = "aiExecutor", destroyMethod = "shutdown")
    public ExecutorService aiExecutor() {
        AtomicInteger index = new AtomicInteger();
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "ai-chat-" + index.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        return Executors.newFixedThreadPool(AI_THREAD_POOL_SIZE, threadFactory);
    }
}
