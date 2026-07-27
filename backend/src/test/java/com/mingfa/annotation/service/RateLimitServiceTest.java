package com.mingfa.annotation.service;

import com.mingfa.annotation.web.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {
    @Test
    void rejectsRequestsBeyondTheWindowLimit() {
        RateLimitService service = new RateLimitService();
        assertDoesNotThrow(() -> service.check("login:127.0.0.1", 2, Duration.ofMinutes(1), "too many"));
        assertDoesNotThrow(() -> service.check("login:127.0.0.1", 2, Duration.ofMinutes(1), "too many"));
        ApiException exception = assertThrows(ApiException.class,
                () -> service.check("login:127.0.0.1", 2, Duration.ofMinutes(1), "too many"));
        assertEquals("RATE_LIMITED", exception.getCode());
    }

    @Test
    void keysHaveIndependentBudgets() {
        RateLimitService service = new RateLimitService();
        service.check("one", 1, Duration.ofMinutes(1), "too many");
        assertDoesNotThrow(() -> service.check("two", 1, Duration.ofMinutes(1), "too many"));
    }
}
