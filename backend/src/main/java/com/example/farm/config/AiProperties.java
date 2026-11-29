package com.example.farm.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 智能导购配置，对应 application.yml 中的 {@code ai.*}。
 *
 * <p>api-key 不写入版本库：推荐用环境变量 AI_API_KEY，或写进本地的
 * {@code backend/config/application-local.yml}。</p>
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /**
     * 大模型 API Key，为空时接口会通过 SSE 返回「未配置」提示，不影响项目启动。
     */
    private String apiKey;

    /**
     * OpenAI 兼容接口地址，支持两种写法：
     * 1. 完整接口地址：{@code https://api.deepseek.com/v1/chat/completions}；
     * 2. 根地址：{@code https://api.deepseek.com} 或 {@code https://api.openai.com/v1}
     *    （由 AiServiceImpl 自动补 {@code /chat/completions}）。
     */
    private String baseUrl = "https://api.deepseek.com/v1/chat/completions";

    /**
     * 模型名：DeepSeek 默认 deepseek-chat，OpenAI 可换成 gpt-4o-mini 等。
     */
    private String model = "deepseek-chat";

    /**
     * 限流配置：按客户端 key（默认 IP）做分钟/天窗口。
     */
    private RateLimit rateLimit = new RateLimit();

    /**
     * 内容安全配置。
     */
    private ContentSafety contentSafety = new ContentSafety();

    @Getter
    @Setter
    public static class RateLimit {

        /**
         * 每分钟最多提问次数。
         */
        private int maxRequestsPerMinute = 8;

        /**
         * 每天最多提问次数。
         */
        private int maxRequestsPerDay = 100;
    }

    @Getter
    @Setter
    public static class ContentSafety {

        /**
         * 是否开启输入/输出敏感词过滤。
         */
        private boolean enabled = true;
    }
}
