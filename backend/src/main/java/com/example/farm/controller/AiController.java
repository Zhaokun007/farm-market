package com.example.farm.controller;

import cn.hutool.core.util.StrUtil;
import com.example.farm.common.BusinessException;
import com.example.farm.common.ResultCode;
import com.example.farm.service.AiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * AI 智能导购：游客可访问（已加入 WebMvcConfig 白名单），使用 SSE 流式返回回答。
 */
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private static final int MAX_MESSAGE_LENGTH = 500;

    @Resource
    private AiService aiService;

    /**
     * 流式问答：事件 data 为 JSON（content/done/error），详见接口约定第 9 节。
     *
     * <p>限流按客户端 IP；生产环境应只信任受控 Nginx 传入的 X-Forwarded-For，
     * 并把内存限流替换为 Redis 共享计数。</p>
     */
    @GetMapping("/chat")
    public SseEmitter chat(@RequestParam(required = false) String message,
                           HttpServletRequest request) {
        String text = StrUtil.trim(message);
        if (StrUtil.isBlank(text)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "问题内容不能为空");
        }
        if (text.length() > MAX_MESSAGE_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "问题内容最长500个字符");
        }
        return aiService.chat(text, resolveClientKey(request));
    }

    /** 取客户端标识用于限流：优先 X-Forwarded-For 的第一个地址，否则用远端 IP。 */
    private String resolveClientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StrUtil.isNotBlank(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
