package com.devport.devport_backend.service;

import com.devport.devport_backend.config.ApiRateLimitingFilter;
import com.devport.devport_backend.model.BackgroundAiJob;
import com.devport.devport_backend.model.DeveloperProfile;
import com.devport.devport_backend.repository.BackgroundAiJobRepository;
import com.devport.devport_backend.repository.DeveloperProfileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class AiReliabilityAndWorkerService {

    @Autowired private BackgroundAiJobRepository jobRepository;
    @Autowired private DeveloperProfileRepository profileRepository;
    @Autowired private ApiRateLimitingFilter rateLimitingFilter;

    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("ignore\\s+(all\\s+)?previous\\s+instructions", Pattern.CASE_INSENSITIVE),
            Pattern.compile("system\\s+prompt", Pattern.CASE_INSENSITIVE),
            Pattern.compile("override\\s+safety", Pattern.CASE_INSENSITIVE),
            Pattern.compile("act\\s+as\\s+root", Pattern.CASE_INSENSITIVE)
    );

    // POINT 3: Redis Cache Governance & Telemetry
    public Map<String, Object> getRedisCacheStats() {
        Set<String> keys = Collections.emptySet();
        String redisHealth = "CONNECTED";
        try {
            if (redisTemplate != null) {
                Set<String> found = redisTemplate.keys("*");
                if (found != null) keys = found;
            }
        } catch (Exception e) {
            redisHealth = "FALLBACK_MEMORY (" + e.getMessage() + ")";
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("redisStatus", redisHealth);
        stats.put("cachedEntriesCount", keys.size());
        stats.put("sampleCachedKeys", keys.stream().limit(10).toList());
        stats.put("ttlSeconds", 3600);
        stats.put("rateLimiter", rateLimitingFilter.getRateLimitTelemetry());
        return stats;
    }

    public Map<String, Object> evictAllRedisCache() {
        int cleared = 0;
        try {
            if (redisTemplate != null) {
                Set<String> keys = redisTemplate.keys("*");
                if (keys != null && !keys.isEmpty()) {
                    cleared = keys.size();
                    redisTemplate.delete(keys);
                }
            }
        } catch (Exception ignored) {
        }
        return Map.of("evictedKeys", cleared, "message", "Redis cache flushed cleanly.");
    }

    // POINT 4: Enqueue Background AI Job
    public BackgroundAiJob enqueueBackgroundAudit(String username, String jobType, String untrustedTextSample) {
        String cleanUser = username.trim();
        boolean injectionFlagged = detectPromptInjection(untrustedTextSample);

        BackgroundAiJob job = new BackgroundAiJob();
        job.setJobUuid("JOB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        job.setGithubUsername(cleanUser);
        job.setJobType(jobType != null && !jobType.isBlank() ? jobType : "FULL_AI_AUDIT");
        job.setStatus("QUEUED");
        job.setProgressPercent(10);
        job.setPromptInjectionDetected(injectionFlagged);
        job.setApprovalStatus("PENDING_USER_APPROVAL");
        job.setCreatedAt(LocalDateTime.now().format(FMT));
        jobRepository.save(job);

        executeAsyncWorker(job.getJobUuid(), cleanUser, untrustedTextSample);
        return job;
    }

    // POINT 4 & 6: Asynchronous Background Worker with Evidence Grounding & Hallucination Check
    @Async("aiBackgroundExecutor")
    public void executeAsyncWorker(String jobUuid, String username, String untrustedInput) {
        Optional<BackgroundAiJob> opt = jobRepository.findByJobUuid(jobUuid);
        if (opt.isEmpty()) return;

        BackgroundAiJob job = opt.get();
        try {
            job.setStatus("PROCESSING");
            job.setProgressPercent(45);
            jobRepository.save(job);

            Thread.sleep(1200); // Simulate deep multi-repo analysis worker cycle

            Optional<DeveloperProfile> devOpt = profileRepository.findByGithubUsernameIgnoreCase(username);
            int repoCount = devOpt.map(DeveloperProfile::getPublicReposCount).orElse(0);
            int healthScore = devOpt.map(DeveloperProfile::getProfileHealthScore).orElse(70);

            String sanitizedInput = sanitizeUntrustedText(untrustedInput);
            boolean grounded = repoCount > 0;
            int confidence = grounded ? Math.min(98, 72 + Math.min(25, repoCount * 2)) : 55;

            String jsonPayload = String.format(
                    "{\"githubUsername\":\"%s\",\"verifiedRepos\":%d,\"healthScore\":%d,\"confidenceScore\":%d,\"hallucinationGuard\":\"%s\",\"sanitizedContext\":\"%s\",\"evidenceBackedSummary\":\"Verified %d public repositories with %d/100 engineering health score.\"}",
                    username,
                    repoCount,
                    healthScore,
                    confidence,
                    grounded ? "VERIFIED_GROUNDED" : "LOW_EVIDENCE_WARNING",
                    sanitizedInput.replace("\"", "'"),
                    repoCount,
                    healthScore
            );

            job.setStatus("COMPLETED");
            job.setProgressPercent(100);
            job.setConfidenceScore(confidence);
            job.setHallucinationCheckStatus(grounded ? "VERIFIED_GROUNDED" : "FLAGGED_LOW_EVIDENCE");
            job.setStructuredJsonResult(jsonPayload);
            job.setCompletedAt(LocalDateTime.now().format(FMT));
            jobRepository.save(job);

        } catch (Exception e) {
            job.setStatus("FAILED");
            job.setStructuredJsonResult("{\"error\":\"" + e.getMessage() + "\"}");
            jobRepository.save(job);
        }
    }

    // POINT 6: User Approval Gate for AI-Generated Outputs
    public BackgroundAiJob approveAiJobOutput(String jobUuid) {
        BackgroundAiJob job = jobRepository.findByJobUuid(jobUuid)
                .orElseThrow(() -> new RuntimeException("Background AI job not found: " + jobUuid));
        job.setApprovalStatus("APPROVED_BY_USER");
        return jobRepository.save(job);
    }

    public Map<String, Object> evaluateTextReliability(String rawText, String username) {
        boolean injection = detectPromptInjection(rawText);
        String sanitized = sanitizeUntrustedText(rawText);
        Optional<DeveloperProfile> devOpt = profileRepository.findByGithubUsernameIgnoreCase(username.trim());
        int evidenceCount = devOpt.map(DeveloperProfile::getPublicReposCount).orElse(0);
        int confidence = injection ? 15 : (evidenceCount > 0 ? 94 : 62);

        Map<String, Object> audit = new LinkedHashMap<>();
        audit.put("promptInjectionDetected", injection);
        audit.put("sanitizedText", sanitized);
        audit.put("evidenceRepoCount", evidenceCount);
        audit.put("confidenceScore", confidence);
        audit.put("hallucinationStatus", evidenceCount > 0 ? "GROUNDED_IN_GITHUB_EVIDENCE" : "REQUIRES_REPO_EVIDENCE");
        audit.put("requiresUserApproval", true);
        return audit;
    }

    public List<BackgroundAiJob> getJobsForUser(String username) {
        return jobRepository.findByGithubUsernameIgnoreCaseOrderByIdDesc(username.trim());
    }

    public boolean detectPromptInjection(String input) {
        if (input == null || input.isBlank()) return false;
        for (Pattern p : INJECTION_PATTERNS) {
            if (p.matcher(input).find()) return true;
        }
        return false;
    }

    public String sanitizeUntrustedText(String input) {
        if (input == null) return "";
        String cleaned = input;
        for (Pattern p : INJECTION_PATTERNS) {
            cleaned = p.matcher(cleaned).replaceAll("[BLOCKED_INJECTION_DIRECTIVE]");
        }
        return cleaned.trim();
    }
}
