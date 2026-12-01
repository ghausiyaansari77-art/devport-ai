package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.AiReliabilityAndWorkerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform/ops")
@CrossOrigin(origins = "*")
@Tag(name = "Part 5: Platform Engineering (Redis Cache, Async Workers, Rate Limit & AI Safety)", description = "Redis Caching, Background Job Queue, Rate Limiting & AI Reliability APIs")
public class PlatformOpsController {

    @Autowired
    private AiReliabilityAndWorkerService opsService;

    @Operation(summary = "Inspect Redis Cache & API Rate Limiter Telemetry")
    @GetMapping("/cache-and-ratelimit")
    public ResponseEntity<?> getCacheAndRateStats() {
        return ResponseEntity.ok(opsService.getRedisCacheStats());
    }

    @Operation(summary = "Flush Redis Cache Keys")
    @DeleteMapping("/cache/flush")
    public ResponseEntity<?> flushCache() {
        return ResponseEntity.ok(opsService.evictAllRedisCache());
    }

    @Operation(summary = "Enqueue Asynchronous Background AI Analysis Job")
    @PostMapping("/jobs/enqueue")
    public ResponseEntity<?> enqueueJob(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(opsService.enqueueBackgroundAudit(
                body.getOrDefault("githubUsername", ""),
                body.getOrDefault("jobType", "FULL_AI_AUDIT"),
                body.getOrDefault("untrustedContext", "")
        ));
    }

    @Operation(summary = "List Background AI Jobs & Approval Status for Developer")
    @GetMapping("/jobs/{username}")
    public ResponseEntity<?> listJobs(@PathVariable String username) {
        return ResponseEntity.ok(opsService.getJobsForUser(username));
    }

    @Operation(summary = "User Approval Gate for AI-Generated Report")
    @PostMapping("/jobs/{jobUuid}/approve")
    public ResponseEntity<?> approveJob(@PathVariable String jobUuid) {
        try {
            return ResponseEntity.ok(opsService.approveAiJobOutput(jobUuid));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Run Prompt Injection & Hallucination Guard Audit")
    @PostMapping("/ai-safety/audit")
    public ResponseEntity<?> auditAiSafety(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(opsService.evaluateTextReliability(
                body.getOrDefault("text", ""),
                body.getOrDefault("githubUsername", "")
        ));
    }

        @Autowired
    private com.devport.devport_backend.config.SecurityAndTelemetryFilter telemetryFilter;

    @Operation(summary = "Live API Latency, Error Tracking, Security Posture & AI Usage Telemetry")
    @GetMapping("/monitoring/telemetry")
    public ResponseEntity<?> getMonitoringTelemetry() {
        return ResponseEntity.ok(telemetryFilter.getLiveMonitoringSnapshot());
    }

}
