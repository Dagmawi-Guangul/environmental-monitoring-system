package com.environmental.monitoring.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limiting filter to protect API endpoints from abuse.
 * Uses a simple in-memory token bucket algorithm per IP address.
 */
@Component
@Order(1)
public class RateLimitingFilter implements Filter {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitingFilter.class);

    @Value("${api.rate-limit.requests-per-minute:100}")
    private int requestsPerMinute;

    @Value("${api.rate-limit.enabled:true}")
    private boolean enabled;

    // Map of IP -> (request count, window start time)
    private final Map<String, RateLimitEntry> rateLimitMap = new ConcurrentHashMap<>();

    // Cleanup old entries every 5 minutes
    private long lastCleanup = System.currentTimeMillis();
    private static final long CLEANUP_INTERVAL = 5 * 60 * 1000; // 5 minutes
    private static final long WINDOW_SIZE = 60 * 1000; // 1 minute window

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String clientIp = getClientIp(httpRequest);
        String path = httpRequest.getRequestURI();

        // Skip rate limiting for certain paths
        if (shouldSkipRateLimiting(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Periodic cleanup of old entries
        cleanupOldEntries();

        // Check rate limit
        if (isRateLimited(clientIp)) {
            logger.warn("Rate limit exceeded for IP: {} on path: {}", clientIp, path);
            httpResponse.setStatus(429);
            httpResponse.setContentType("application/json");
            httpResponse.getWriter().write("{\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Please try again later.\"}");
            return;
        }

        // Add rate limit headers
        RateLimitEntry entry = rateLimitMap.get(clientIp);
        if (entry != null) {
            int remaining = Math.max(0, requestsPerMinute - entry.count.get());
            httpResponse.setHeader("X-RateLimit-Limit", String.valueOf(requestsPerMinute));
            httpResponse.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
            httpResponse.setHeader("X-RateLimit-Reset", String.valueOf((entry.windowStart + WINDOW_SIZE) / 1000));
        }

        chain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        // Check for forwarded headers (reverse proxy)
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            // X-Forwarded-For can contain multiple IPs, take the first one
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    private boolean shouldSkipRateLimiting(String path) {
        // Skip rate limiting for static resources, health checks, and WebSocket
        return path.startsWith("/actuator/health") ||
               path.startsWith("/ws") ||
               path.startsWith("/swagger-ui") ||
               path.startsWith("/api-docs") ||
               path.startsWith("/h2-console") ||
               path.endsWith(".css") ||
               path.endsWith(".js") ||
               path.endsWith(".ico") ||
               path.endsWith(".png") ||
               path.endsWith(".jpg");
    }

    private boolean isRateLimited(String clientIp) {
        long now = System.currentTimeMillis();

        RateLimitEntry entry = rateLimitMap.compute(clientIp, (ip, existing) -> {
            if (existing == null || (now - existing.windowStart) > WINDOW_SIZE) {
                // New window
                return new RateLimitEntry(now);
            }
            return existing;
        });

        // Increment and check
        int currentCount = entry.count.incrementAndGet();
        return currentCount > requestsPerMinute;
    }

    private void cleanupOldEntries() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup > CLEANUP_INTERVAL) {
            lastCleanup = now;
            rateLimitMap.entrySet().removeIf(entry ->
                (now - entry.getValue().windowStart) > WINDOW_SIZE * 2
            );
        }
    }

    private static class RateLimitEntry {
        final long windowStart;
        final AtomicInteger count;

        RateLimitEntry(long windowStart) {
            this.windowStart = windowStart;
            this.count = new AtomicInteger(0);
        }
    }
}
