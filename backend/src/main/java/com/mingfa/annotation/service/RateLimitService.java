package com.mingfa.annotation.service;

import com.mingfa.annotation.web.ApiException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {
    private final Map<String, Deque<Instant>> requests = new ConcurrentHashMap<>();

    public void check(String key, int limit, Duration window, String message) {
        Instant cutoff = Instant.now().minus(window);
        Deque<Instant> timestamps = requests.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) timestamps.removeFirst();
            if (timestamps.size() >= limit) throw ApiException.tooManyRequests(message);
            timestamps.addLast(Instant.now());
        }
    }
}
