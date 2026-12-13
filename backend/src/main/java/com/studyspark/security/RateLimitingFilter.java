package com.studyspark.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static class Window {
        long windowStartEpochSec;
        AtomicInteger count;
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private static final int AUTH_LIMIT_PER_MIN = 30;
    private static final int AI_LIMIT_PER_MIN = 20;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = -1;
        if (path.startsWith("/api/auth/")) {
            limit = AUTH_LIMIT_PER_MIN;
        } else if (path.startsWith("/api/ai/")) {
            limit = AI_LIMIT_PER_MIN;
        }

        if (limit > 0) {
            String key = request.getRemoteAddr() + ":" + (path.startsWith("/api/auth/") ? "auth" : "ai");
            long nowSec = Instant.now().getEpochSecond();
            Window window = windows.compute(key, (k, existing) -> {
                if (existing == null || nowSec - existing.windowStartEpochSec >= 60) {
                    Window w = new Window();
                    w.windowStartEpochSec = nowSec;
                    w.count = new AtomicInteger(1);
                    return w;
                }
                existing.count.incrementAndGet();
                return existing;
            });

            if (window.count.get() > limit) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Please try again in a minute.\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
