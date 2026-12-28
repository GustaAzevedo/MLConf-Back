package com.mlconf.adapters.in.web.guard;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Slows down floods, password guessing and scanners before they reach any use case.
 * The counters live in memory, which is right for one instance. With more than one, move them to a shared store.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100) // After the filter that reads the forwarded address, before Spring Security.
class RequestGuard extends OncePerRequestFilter {

    private static final Logger security = LoggerFactory.getLogger("security");
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final Duration MEMORY = Duration.ofMinutes(10);
    private static final Duration BLOCK = Duration.ofMinutes(15);
    /** Routes that check or create a password: the ones worth attacking. */
    private static final Pattern SENSITIVE = Pattern.compile("/(login|team)");

    private final GuardLimits limits;
    private final Cache<String, AtomicInteger> requests = counters(WINDOW);
    private final Cache<String, AtomicInteger> strikes = counters(MEMORY);
    private final Cache<String, Boolean> blocked =
            Caffeine.newBuilder().maximumSize(50_000).expireAfterWrite(BLOCK).build();

    RequestGuard(GuardLimits limits) {
        this.limits = limits;
    }

    static Cache<String, AtomicInteger> counters(Duration window) {
        return Caffeine.newBuilder().maximumSize(100_000).expireAfterWrite(window).build();
    }

    static int count(Cache<String, AtomicInteger> counters, String key) {
        return counters.get(key, unused -> new AtomicInteger()).incrementAndGet();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getServletPath().startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String visitor = Visitor.address(request);
        if (blocked.getIfPresent(visitor) != null) {
            refuse(response, BLOCK);
            return;
        }
        if (overLimit(request, visitor)) {
            strike(visitor, "too-many-requests");
            refuse(response, WINDOW);
            return;
        }
        chain.doFilter(request, response);
        if (request.getAttribute(Visitor.SUSPICIOUS) != null) {
            strike(visitor, "suspicious-requests");
        }
    }

    private boolean overLimit(HttpServletRequest request, String visitor) {
        if (request.getMethod().equals("GET") || request.getMethod().equals("HEAD")) {
            return count(requests, "read " + visitor) > limits.readsPerMinute();
        }
        boolean sensitive = request.getMethod().equals("POST") && SENSITIVE.matcher(request.getServletPath()).matches();
        return count(requests, "write " + visitor) > limits.writesPerMinute()
                || sensitive && count(requests, "sensitive " + visitor) > limits.sensitivePerMinute();
    }

    private void strike(String visitor, String reason) {
        if (count(strikes, visitor) >= limits.strikesToBlock()) {
            blocked.put(visitor, true);
            strikes.invalidate(visitor);
            security.warn("event=visitor-blocked address={} reason={} minutes={}", visitor, reason, BLOCK.toMinutes());
        }
    }

    private static void refuse(HttpServletResponse response, Duration wait) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(wait.toSeconds()));
        response.setContentType("application/json");
        response.getWriter().write("""
                {"code":"TOO_MANY_REQUESTS","message":"too many requests, wait and try again"}""");
    }
}
