package com.nexus.config;

import com.nexus.core.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Per-IP limits. Login and AI endpoints get a stricter limit. */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final RateLimiter general;
    private final RateLimiter sensitive;

    public RateLimitFilter(@Value("${nexus.rate-limit.requests-per-minute}") int perMinute,
                           @Value("${nexus.rate-limit.sensitive-per-minute}") int sensitivePerMinute) {
        this.general = new RateLimiter(perMinute, 60_000, System::currentTimeMillis);
        this.sensitive = new RateLimiter(sensitivePerMinute, 60_000, System::currentTimeMillis);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean strict = path.equals("/api/auth/login") || path.equals("/api/auth/register")
                || path.startsWith("/api/ai/");
        if (!(strict ? sensitive : general).tryAcquire(request.getRemoteAddr())) {
            response.setStatus(429);
            response.setContentType("application/problem+json");
            response.getWriter().write("{\"status\":429,\"detail\":\"Too many requests, wait a minute\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
