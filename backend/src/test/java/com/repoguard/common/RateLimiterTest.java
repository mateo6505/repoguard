package com.repoguard.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class RateLimiterTest {

    @Test
    void blocksRequestsOverLimit() {
        RateLimiter limiter = new RateLimiter(2);

        assertDoesNotThrow(() -> limiter.checkAllowed("user-1"));
        assertDoesNotThrow(() -> limiter.checkAllowed("user-1"));
        assertThrows(ResponseStatusException.class, () -> limiter.checkAllowed("user-1"));
    }
}
