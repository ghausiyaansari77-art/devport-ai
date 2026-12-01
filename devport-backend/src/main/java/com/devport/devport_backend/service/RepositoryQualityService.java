package com.devport.devport_backend.service;

import com.devport.devport_backend.model.RepositoryQualityReport;
import com.devport.devport_backend.repository.RepositoryQualityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RepositoryQualityService {

    private static final Logger logger = LoggerFactory.getLogger(RepositoryQualityService.class);

    @Autowired
    private RepositoryQualityRepository qualityRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "repoQualityReports", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()", unless = "#result == null")
    public RepositoryQualityReport evaluateRepositoryQuality(String username, String repoName) {
        logger.info("Running 8-point Repository Quality Audit for {}/{}", username, repoName);
        return runQualityAudit(username, repoName);
    }

    @CacheEvict(value = "repoQualityReports", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()")
    public RepositoryQualityReport refreshRepositoryQuality(String username, String repoName) {
        logger.info("Evicting cache and re-running Repository Quality Audit for {}/{}", username, repoName);
        return runQualityAudit(username, repoName);
    }
    private RepositoryQualityReport runQualityAudit(String username, String repoName) {
        RepositoryQualityReport report = qualityRepository
                .findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(username, repoName)
                .orElse(new RepositoryQualityReport());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String repoUrl = githubApiUrl + "/repos/" + username + "/" + repoName;
        ResponseEntity<Map> repoRes = restTemplate.exchange(repoUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> repoData = repoRes.getBody();
        if (repoData == null) {
            throw new RuntimeException("Repository not found: " + username + "/" + repoName);
        }

        String defaultBranch = (String) repoData.getOrDefault("default_branch", "main");
        List<String> paths = fetchTreePaths(username, repoName, defaultBranch, entity);

        boolean hasReadme = false;
        boolean hasTests = false;
        boolean hasGitignore = false;
        boolean hasEnvExample = false;
        boolean hasCommittedEnv = false;
        String configFile = null;
        String sampleSourceFile = null;
        int modularDirsCount = 0;

        for (String p : paths) {
            String lower = p.toLowerCase();
            if (lower.endsWith("readme.md")) hasReadme = true;
            if (lower.contains("test/") || lower.contains("__tests__") || lower.endsWith("test.java") || lower.endsWith(".spec.js") || lower.endsWith(".test.js")) {
                hasTests = true;
            }
            if (lower.endsWith(".gitignore")) hasGitignore = true;
            if (lower.endsWith(".env.example") || lower.endsWith("application.properties") || lower.endsWith("application.yml")) {
                hasEnvExample = true;
            }
            if (lower.equals(".env") || lower.endsWith("/.env")) {
                hasCommittedEnv = true;
            }
            if (configFile == null && (lower.equals("pom.xml") || lower.equals("package.json") || lower.equals("requirements.txt") || lower.equals("build.gradle"))) {
                configFile = p;
            }
            if (sampleSourceFile == null && isSourceFile(lower)) {
                sampleSourceFile = p;
            }
            if (p.contains("/")) modularDirsCount++;
        }

        String readmeContent = hasReadme ? fetchSnippet(username, repoName, "README.md", entity, 900) : "Missing README.md";
        String configContent = configFile != null ? fetchSnippet(username, repoName, configFile, entity, 1000) : "No dependency manifest found";
        String sourceContent = sampleSourceFile != null ? fetchSnippet(username, repoName, sampleSourceFile, entity, 1400) : "No source code file inspected";

        String prompt = buildQualityAuditPrompt(
                repoName, hasReadme, hasTests, hasGitignore, hasEnvExample, hasCommittedEnv,
                modularDirsCount, configFile, sampleSourceFile, readmeContent, configContent, sourceContent
        );

        String aiResponse = callGeminiEngine(prompt);
        parseQualityAuditResponse(report, aiResponse, hasReadme, hasTests, hasCommittedEnv, configFile != null);

        report.setGithubUsername(username);
        report.setRepoName(repoName);
        report.setSecurityDisclaimer("Disclaimer: Security findings are automated preliminary static observations (e.g., configuration and secret-exposure hygiene) and do not constitute a comprehensive security audit or penetration test.");
        report.setAuditedAt(LocalDateTime.now().toString());

        return qualityRepository.save(report);
    }

    private String buildQualityAuditPrompt(String repoName, boolean hasReadme, boolean hasTests,
                                           boolean hasGitignore, boolean hasEnvExample, boolean hasCommittedEnv,
                                           int modularDirs, String configFile, String sourceFile,
                                           String readme, String config, String source) {
        return "You are a Principal Software Quality & Reliability Auditor evaluating repository '" + repoName + "'.\n" +
               "Base your ratings STRICTLY on the verified repository evidence below.\n\n" +
               "=== QUALITY SIGNALS ===\n" +
               "Modular File Paths Count: " + modularDirs + "\n" +
               "Has README.md: " + hasReadme + "\n" +
               "Has Automated Tests: " + hasTests + "\n" +
               "Has .gitignore: " + hasGitignore + " | Has Config/Env Template: " + hasEnvExample + "\n" +
               "Committed Raw .env File Detected (Security Risk): " + hasCommittedEnv + "\n" +
               "Dependency File (" + configFile + "):\n" + config + "\n\n" +
               "README Snippet:\n" + readme + "\n\n" +
               "Source Code Sample (" + sourceFile + "):\n" + source + "\n\n" +
               "=== STRICT OUTPUT FORMAT ===\n" +
               "Return exactly 11 lines separated by newline (no markdown or bullets):\n" +
               "Line 1: Overall Quality Score (integer 0-100)\n" +
               "Line 2: Code Structure rating (Good, Average, or Poor)\n" +
               "Line 3: Documentation rating (Good, Average, or Poor)\n" +
               "Line 4: Maintainability rating (Good, Average, or Poor)\n" +
               "Line 5: Testing rating (Good, Average, or Poor)\n" +
               "Line 6: Dependencies rating (Good, Average, or Poor)\n" +
               "Line 7: Error Handling rating (Good, Average, or Poor)\n" +
               "Line 8: Security rating (Good, Needs Review, or High Risk)\n" +
               "Line 9: Configuration rating (Good, Average, or Poor)\n" +
               "Line 10: 3 concrete Quality Observations separated by ';;'\n" +
               "Line 11: 3 actionable Remediation Steps separated by ';;'\n";
    }
    private void parseQualityAuditResponse(RepositoryQualityReport report, String rawText,
                                           boolean hasReadme, boolean hasTests, boolean hasCommittedEnv, boolean hasConfig) {
        String[] lines = rawText.trim().split("\n");
        List<String> cleanLines = new ArrayList<>();
        for (String l : lines) {
            if (!l.trim().isEmpty()) cleanLines.add(l.trim());
        }

        int score = 65;
        try {
            if (!cleanLines.isEmpty()) {
                score = Integer.parseInt(cleanLines.get(0).replaceAll("[^0-9]", ""));
                score = Math.min(100, Math.max(10, score));
            }
        } catch (NumberFormatException ignored) {
        }
        report.setOverallQualityScore(score);

        report.setCodeStructureRating(extractRating(cleanLines, 1, "Average"));
        report.setDocumentationRating(extractRating(cleanLines, 2, hasReadme ? "Average" : "Poor"));
        report.setMaintainabilityRating(extractRating(cleanLines, 3, "Average"));
        report.setTestingRating(extractRating(cleanLines, 4, hasTests ? "Good" : "Poor"));
        report.setDependenciesRating(extractRating(cleanLines, 5, hasConfig ? "Good" : "Average"));
        report.setErrorHandlingRating(extractRating(cleanLines, 6, "Average"));
        report.setSecurityRating(hasCommittedEnv ? "Needs Review" : extractRating(cleanLines, 7, "Needs Review"));
        report.setConfigurationRating(extractRating(cleanLines, 8, hasConfig ? "Good" : "Average"));

        List<String> obsList = new ArrayList<>();
        if (cleanLines.size() > 9) {
            for (String o : cleanLines.get(9).split(";;")) {
                if (!o.trim().isEmpty()) obsList.add(o.trim());
            }
        }
        if (obsList.isEmpty()) {
            obsList.add(hasTests ? "Automated test files detected in repository structure." : "No automated unit or integration tests detected.");
            obsList.add(hasReadme ? "Project includes README.md documentation." : "Repository lacks a README.md file.");
        }
        report.setQualityObservations(obsList);

        List<String> remList = new ArrayList<>();
        if (cleanLines.size() > 10) {
            for (String r : cleanLines.get(10).split(";;")) {
                if (!r.trim().isEmpty()) remList.add(r.trim());
            }
        }
        if (remList.isEmpty()) {
            if (!hasTests) remList.add("Implement automated unit and integration tests for critical modules.");
            if (hasCommittedEnv) remList.add("Remove raw .env file from version control and add it to .gitignore immediately.");
            remList.add("Ensure standardized try-catch exception handling and environment variable templates.");
        }
        report.setRemediationSteps(remList);
    }

    private String extractRating(List<String> lines, int idx, String fallback) {
        if (lines.size() <= idx) return fallback;
        String val = lines.get(idx);
        if (val.contains(":")) val = val.substring(val.indexOf(":") + 1).trim();
        return val.replace("*", "").trim();
    }

    private boolean isSourceFile(String lowerPath) {
        if (lowerPath.contains("node_modules") || lowerPath.contains("target/") || lowerPath.contains(".min.")) return false;
        return lowerPath.endsWith(".java") || lowerPath.endsWith(".jsx") || lowerPath.endsWith(".tsx") ||
               lowerPath.endsWith(".py") || lowerPath.endsWith(".js") || lowerPath.endsWith(".ts") ||
               lowerPath.endsWith(".go") || lowerPath.endsWith(".cpp") || lowerPath.endsWith(".c");
    }

    private List<String> fetchTreePaths(String username, String repoName, String branch, HttpEntity<String> entity) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/git/trees/" + branch + "?recursive=1";
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = res.getBody();
            List<String> paths = new ArrayList<>();
            if (body != null && body.containsKey("tree")) {
                List<Map<String, Object>> tree = (List<Map<String, Object>>) body.get("tree");
                for (Map<String, Object> node : tree) {
                    paths.add((String) node.get("path"));
                }
            }
            return paths;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String fetchSnippet(String username, String repoName, String filePath, HttpEntity<String> entity, int maxChars) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/contents/" + filePath;
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = res.getBody();
            if (body != null && body.containsKey("content")) {
                String base64Content = (String) body.get("content");
                byte[] decoded = Base64.getMimeDecoder().decode(base64Content);
                String text = new String(decoded, StandardCharsets.UTF_8);
                return text.length() > maxChars ? text.substring(0, maxChars) : text;
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private String callGeminiEngine(String promptText) {
        try {
            String fullUrl = geminiApiUrl + "?key=" + geminiApiKey;
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> part = Map.of("text", promptText);
            Map<String, Object> content = Map.of("parts", List.of(part));
            Map<String, Object> requestBody = Map.of("contents", List.of(content));

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(fullUrl, request, Map.class);

            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("candidates")) {
                List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
                Map<String, Object> contentMap = (Map<String, Object>) candidates.get(0).get("content");
                List<Map<String, Object>> parts = (List<Map<String, Object>>) contentMap.get("parts");
                return (String) parts.get(0).get("text");
            }
        } catch (Exception e) {
            logger.error("Gemini API error in RepositoryQualityService: {}", e.getMessage());
        }
        return "";
    }

    private HttpHeaders createGitHubHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "DevPort-AI-Architect");
        if (githubApiToken != null && !githubApiToken.trim().isEmpty()) {
            headers.set("Authorization", "Bearer " + githubApiToken.trim());
        }
        return headers;
    }
}

