package com.rentigo.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter for authentication endpoints.
 * Allows 5 requests per minute per IP address for /api/v1/auth/login and /api/v1/auth/register.
 * Note: For production, replace with a distributed store (Redis) via Resilience4j or Spring Cloud Gateway.
 */
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final int MAX_ATTEMPTS = 5;
    private static final long WINDOW_SECONDS = 60;

    private final Map<String, RateWindow> attempts = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        if (!path.equals("/api/v1/auth/login") && !path.equals("/api/v1/auth/register")) {
            filterChain.doFilter(request, response);
            return;
        }

        String ip = getClientIp(request);
        String key = ip + ":" + path;
        Instant now = Instant.now();

        RateWindow window = attempts.computeIfAbsent(key, k -> new RateWindow(now));

        // Reset window if expired
        if (now.isAfter(window.windowStart().plusSeconds(WINDOW_SECONDS))) {
            window = new RateWindow(now);
            attempts.put(key, window);
        }

        if (window.count() >= MAX_ATTEMPTS) {
            response.setStatus(429);
            response.setHeader("Content-Type", "application/json");
            response.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many attempts. Try again later.\"}");
            return;
        }

        window.increment();
        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String xri = request.getHeader("X-Real-IP");
        if (xri != null && !xri.isBlank()) {
            return xri.trim();
        }
        return request.getRemoteAddr();
    }

    private static class RateWindow {
        private final Instant windowStart;
        private final AtomicInteger count = new AtomicInteger(0);

        RateWindow(Instant windowStart) {
            this.windowStart = windowStart;
        }

        Instant windowStart() {
            return windowStart;
        }

        int count() {
            return count.get();
        }

        void increment() {
            count.incrementAndGet();
        }

        void reset(Instant newStart) {
            count.set(0);
            // windowStart is final, can't change; but we replace the whole object in map
        }
    }
}