package com.example.farm.service;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface AiService {

    /**
     * 发起一次流式对话，返回按 SSE 增量输出回答的 emitter。
     *
     * <p>事件 data 为 JSON：内容片段 {@code {"type":"content","content":"..."}}，
     * 结束 {@code {"type":"done"}}，错误 {@code {"type":"error","message":"..."}}。</p>
     *
     * @param message   用户问题
     * @param clientKey 限流客户端标识（Controller 传入 IP）
     */
    SseEmitter chat(String message, String clientKey);
}
