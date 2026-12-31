package com.devcamp.realestate.service;

import com.devcamp.realestate.exception.ApiException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Giới hạn tần suất gọi API AI theo cửa sổ trượt 60 giây. */
@Component
public class AiRateLimiter {

    private static final long WINDOW_MS = 60_000L;
    private static final int CLEANUP_THRESHOLD = 500;

    private final int maxRequestsPerMinute;
    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public AiRateLimiter(@Value("${app.ai.rate-limit-per-minute:20}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = Math.max(1, maxRequestsPerMinute);
    }

    public void check(String key) {
        String safeKey = (key == null || key.isBlank()) ? "anonymous" : key;
        long now = System.currentTimeMillis();
        long cutoff = now - WINDOW_MS;
        if (buckets.size() > CLEANUP_THRESHOLD) {
            prune(cutoff);
        }
        Deque<Long> timestamps = buckets.computeIfAbsent(safeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Bạn gửi yêu cầu AI quá nhanh, vui lòng thử lại sau ít phút");
            }
            timestamps.addLast(now);
        }
    }

    private void prune(long cutoff) {
        Iterator<Map.Entry<String, Deque<Long>>> it = buckets.entrySet().iterator();
        while (it.hasNext()) {
            Deque<Long> q = it.next().getValue();
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst() <= cutoff) {
                    q.pollFirst();
                }
                if (q.isEmpty()) {
                    it.remove();
                }
            }
        }
    }
}
