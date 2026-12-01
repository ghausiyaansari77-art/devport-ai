package com.devport.devport_backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class SecurityAndTelemetryFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(SecurityAndTelemetryFilter.class);

    private final AtomicLong totalApiRequests = new AtomicLong(0);
    private final AtomicLong totalServerErrors = new AtomicLong(0);
    private final AtomicLong totalLatencyMs = new AtomicLong(0);
    private final AtomicLong aiEndpointCalls = new AtomicLong(0);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        // Point 7: Enterprise Browser & XSS Security Headers
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        long start = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - start;
            totalApiRequests.incrementAndGet();
            totalLatencyMs.addAndGet(duration);

            if (uri.contains("/ai") || uri.contains("/analyze") || uri.contains("/resume") || uri.contains("/interview")) {
                aiEndpointCalls.incrementAndGet();
            }

            if (response.getStatus() >= 500) {
                totalServerErrors.incrementAndGet();
                log.error("[ALERT] 5xx Server Error on {} {} -> Status {} ({} ms)", request.getMethod(), uri, response.getStatus(), duration);
            } else {
                log.info("[TELEMETRY] {} {} -> {} ({} ms)", request.getMethod(), uri, response.getStatus(), duration);
            }
        }
    }

    public Map<String, Object> getLiveMonitoringSnapshot() {
        long reqs = totalApiRequests.get();
        long avgLatency = reqs > 0 ? (totalLatencyMs.get() / reqs) : 0;

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("totalTrackedApiRequests", reqs);
        snapshot.put("averageApiLatencyMs", avgLatency);
        snapshot.put("serverErrorCount5xx", totalServerErrors.get());
        snapshot.put("aiPipelineInvocations", aiEndpointCalls.get());
        snapshot.put("securityHardening", Map.of(
                "sqlInjectionProtection", "Parameterized JPA / Hibernate PreparedStatements",
                "xssHeaders", "X-XSS-Protection, nosniff, X-Frame-Options: DENY",
                "secretsManagement", "Externalized .env + Cloud Secret Injection"
        ));
        return snapshot;
    }
}
