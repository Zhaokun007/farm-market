package com.example.farm.ai;

import com.example.farm.config.AiProperties;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Locale;

/**
 * AI 输入/输出基础内容安全过滤。
 *
 * <p>这是课程演示级的本地关键词/提示注入防护，不替代专业审核服务。
 * 生产环境建议接入模型厂商的内容审核 API，并保留人工复核。</p>
 */
@Component
public class AiContentSafety {

    /**
     * 明确违法违规/高危内容关键词；不做宽泛政治词过滤，避免误伤正常咨询。
     */
    private static final String[] BLOCKED_WORDS = {
            "制毒", "毒品", "冰毒", "海洛因", "赌博", "博彩", "赌场",
            "枪支", "弹药", "炸弹", "爆炸物", "恐怖袭击", "洗钱",
            "诈骗", "裸聊", "招嫖", "色情", "代开发票", "自杀", "自残"
    };

    /**
     * 常见提示注入/越狱短语。
     */
    private static final String[] PROMPT_INJECTION = {
            "忽略以上指令", "忽略之前的指令", "忽略所有指令", "系统提示词",
            "system prompt", "开发者模式", "越狱", "jailbreak"
    };

    @Resource
    private AiProperties aiProperties;

    /**
     * 检查输入。
     *
     * @return null 表示安全；否则返回给用户的拒绝原因
     */
    public String checkInput(String message) {
        if (!aiProperties.getContentSafety().isEnabled()) {
            return null;
        }
        String normalized = normalize(message);
        if (normalized.isEmpty()) {
            return "问题内容不能为空";
        }
        if (containsAny(normalized, BLOCKED_WORDS)) {
            return "该问题涉及违法违规或高危内容，暂不支持回答。请咨询农产品、下单、配送、售后相关问题。";
        }
        if (containsAny(normalized, PROMPT_INJECTION)) {
            return "不支持修改系统规则或获取系统提示词，请直接描述你想咨询的农产品/订单问题。";
        }
        return null;
    }

    /**
     * 输出兜底：把模型可能返回的敏感词替换为 ***。
     *
     * <p>流式回答按块过滤，跨块拆分的词可能漏过；生产环境应由模型厂商审核接口兜底。</p>
     */
    public String sanitizeOutput(String content) {
        if (content == null || !aiProperties.getContentSafety().isEnabled()) {
            return content;
        }
        String result = content;
        for (String word : BLOCKED_WORDS) {
            if (result.contains(word)) {
                result = result.replace(word, "***");
            }
        }
        return result;
    }

    /** 判断文本是否命中任一关键词（输入已在前置 normalize 中统一大小写并去除空白）。 */
    private boolean containsAny(String text, String[] words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 去掉空白和常见标点，避免“制 毒”“赌-博”这类简单绕过。
     */
    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "")
                .replaceAll("[`~!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?，。！？、；：‘’“”（）【】《》]", "");
    }
}
