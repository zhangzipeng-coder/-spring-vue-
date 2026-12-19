package com.shiguang.mall.common;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 单实例内存限流（需求 5.9 / 9.2）：固定窗口计数，重启后清零。
 */
@Component
public class RateLimiterService {
    private final Cache<String, WindowCounter> cache = Caffeine.newBuilder()
            .maximumSize(200_000)
            .expireAfterAccess(Duration.ofHours(25))
            .build();

    public boolean tryAcquire(String key, int limit, Duration window) {
        long now = System.currentTimeMillis();
        WindowCounter counter = cache.get(key, k -> new WindowCounter(now, window.toMillis()));
        synchronized (counter) {
            if (now - counter.windowStart >= counter.windowMs) {
                counter.windowStart = now;
                counter.count.set(0);
            }
            if (counter.count.get() >= limit) return false;
            counter.count.incrementAndGet();
            return true;
        }
    }

    public long retryAfterSeconds(String key, Duration window) {
        WindowCounter counter = cache.getIfPresent(key);
        if (counter == null) return 1;
        long remainMs = counter.windowStart + counter.windowMs - System.currentTimeMillis();
        return Math.max(1, (remainMs + 999) / 1000);
    }

    public int currentCount(String key) {
        WindowCounter counter = cache.getIfPresent(key);
        return counter == null ? 0 : counter.count.get();
    }

    public void reset(String key) {
        cache.invalidate(key);
    }

    private static final class WindowCounter {
        long windowStart;
        final long windowMs;
        final AtomicInteger count = new AtomicInteger();

        WindowCounter(long windowStart, long windowMs) {
            this.windowStart = windowStart;
            this.windowMs = windowMs;
        }
    }
}
