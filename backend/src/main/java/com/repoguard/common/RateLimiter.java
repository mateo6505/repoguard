package com.repoguard.common;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class RateLimiter {

    private final int maxRequestsPerMinute;
    private final ConcurrentHashMap<String, Deque<Instant>> requestTimes = new ConcurrentHashMap<>();

    public RateLimiter(@Value("${repoguard.rate-limit.max-requests-per-minute:10}") int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    public void checkAllowed(String userKey) {
        Deque<Instant> timestamps = requestTimes.computeIfAbsent(userKey, k -> new ArrayDeque<>());
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(60);

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Rate limit exceeded. Please wait a minute before starting another scan.");
            }
            timestamps.addLast(now);
        }
    }
}
