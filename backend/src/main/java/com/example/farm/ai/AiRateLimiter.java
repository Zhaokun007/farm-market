package com.example.farm.ai;

import cn.hutool.core.util.StrUtil;
import com.example.farm.config.AiProperties;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * AI 接口轻量限流器：按客户端 key（默认 IP）做分钟/天滑动窗口。
 *
 * <p>当前项目单实例部署，使用内存计数即可；生产环境多实例/负载均衡时应换成 Redis。</p>
 */
@Component
public class AiRateLimiter {

    private static final long ONE_MINUTE = 60_000L;
    private static final long ONE_DAY = 24 * 60 * 60 * 1000L;
    private static final int CLEANUP_EVERY_CALLS = 256;
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    @Resource
    private AiProperties aiProperties;

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong calls = new AtomicLong();

    /**
     * 尝试消费一次提问额度。
     *
     * @param clientKey 客户端标识，空值时归为 unknown
     * @return true 允许；false 超出分钟/天限制
     */
    public boolean tryAcquire(String clientKey) {
        AiProperties.RateLimit config = aiProperties.getRateLimit();
        int maxPerMinute = Math.max(1, config.getMaxRequestsPerMinute());
        int maxPerDay = Math.max(maxPerMinute, config.getMaxRequestsPerDay());

        long now = System.currentTimeMillis();
        String key = StrUtil.blankToDefault(StrUtil.trim(clientKey), "unknown");
        Window window = windows.computeIfAbsent(key, ignored -> new Window());

        synchronized (window) {
            // 清理一分钟之前的记录
            while (!window.minuteTimestamps.isEmpty()
                    && window.minuteTimestamps.peekFirst() <= now - ONE_MINUTE) {
                window.minuteTimestamps.pollFirst();
            }
            if (window.minuteTimestamps.size() >= maxPerMinute) {
                return false;
            }

            // 天窗口滚动重置
            if (window.dayStart == 0L || now - window.dayStart >= ONE_DAY) {
                window.dayStart = now;
                window.dayCount = 0;
            }
            if (window.dayCount >= maxPerDay) {
                return false;
            }

            window.minuteTimestamps.addLast(now);
            window.dayCount++;
        }

        cleanupIfNeeded(now);
        return true;
    }

    /**
     * 防止被大量伪造 key 占满内存：定期清除一天内没有请求的窗口。
     */
    private void cleanupIfNeeded(long now) {
        if (calls.incrementAndGet() % CLEANUP_EVERY_CALLS != 0
                || windows.size() <= MAX_TRACKED_CLIENTS) {
            return;
        }
        Iterator<Map.Entry<String, Window>> iterator = windows.entrySet().iterator();
        while (iterator.hasNext()) {
            Window window = iterator.next().getValue();
            synchronized (window) {
                if (window.minuteTimestamps.isEmpty()
                        && (window.dayStart == 0L || now - window.dayStart >= ONE_DAY)) {
                    iterator.remove();
                }
            }
        }
    }

    private static class Window {
        private final Deque<Long> minuteTimestamps = new ArrayDeque<>();
        private long dayStart;
        private int dayCount;
    }
}
