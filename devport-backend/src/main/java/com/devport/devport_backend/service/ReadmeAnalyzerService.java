package com.devport.devport_backend.service;

import com.devport.devport_backend.model.ReadmeAnalysisReport;
import com.devport.devport_backend.repository.ReadmeAnalysisRepository;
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
public class ReadmeAnalyzerService {

    private static final Logger logger = LoggerFactory.getLogger(ReadmeAnalyzerService.class);

    @Autowired
    private ReadmeAnalysisRepository readmeRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "readmeReports", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()", unless = "#result == null")
    public ReadmeAnalysisReport analyzeReadme(String username, String repoName) {
        logger.info("Analyzing README documentation for {}/{}", username, repoName);
        return executeReadmeAnalysis(username, repoName);
    }

    @CacheEvict(value = "readmeReports", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()")
    public ReadmeAnalysisReport refreshReadmeAnalysis(String username, String repoName) {
        logger.info("Refreshing README documentation analysis for {}/{}", username, repoName);
        return executeReadmeAnalysis(username, repoName);
    }

    private ReadmeAnalysisReport executeReadmeAnalysis(String username, String repoName) {
        ReadmeAnalysisReport report = readmeRepository
                .findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(username, repoName)
                .orElse(new ReadmeAnalysisReport());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        // Fetch Repo Metadata & Languages
        String repoUrl = githubApiUrl + "/repos/" + username + "/" + repoName;
        ResponseEntity<Map> repoRes = restTemplate.exchange(repoUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> repoData = repoRes.getBody();
        if (repoData == null) {
            throw new RuntimeException("Repository not found: " + username + "/" + repoName);
        }

        String description = (String) repoData.getOrDefault("description", "No repository description provided.");
        String defaultBranch = (String) repoData.getOrDefault("default_branch", "main");
        List<String> treePaths = fetchTreePaths(username, repoName, defaultBranch, entity);

        // Fetch actual README.md content
        String readmeContent = fetchFileText(username, repoName, "README.md", entity);
        boolean exists = readmeContent != null && !readmeContent.isBlank();
        report.setReadmeExists(exists);

        // Evaluate 8 Essential Sections
        String lower = exists ? readmeContent.toLowerCase() : "";
        boolean hasDesc = exists && (readmeContent.length() > 80 || lower.contains("overview") || lower.contains("about"));
        boolean hasInstall = exists && (lower.contains("install") || lower.contains("setup") || lower.contains("getting started") || lower.contains("npm ") || lower.contains("mvn "));
        boolean hasTech = exists && (lower.contains("tech stack") || lower.contains("technologies") || lower.contains("built with") || lower.contains("dependencies"));
        boolean hasScreenshots = exists && (lower.contains("![") || lower.contains("<img") || lower.contains("screenshot") || lower.contains("demo"));
        boolean hasFeatures = exists && (lower.contains("feature") || lower.contains("capabilities") || lower.contains("highlights"));
        boolean hasUsage = exists && (lower.contains("usage") || lower.contains("how to use") || lower.contains("example") || lower.contains("run"));
        boolean hasApiDocs = exists && (lower.contains("api") || lower.contains("endpoint") || lower.contains("/api/") || lower.contains("swagger"));
        boolean hasContrib = exists && (lower.contains("contribut") || lower.contains("pull request") || lower.contains("license"));

        report.setHasProjectDescription(hasDesc);
        report.setHasInstallationGuide(hasInstall);
        report.setHasTechStack(hasTech);
        report.setHasScreenshots(hasScreenshots);
        report.setHasFeaturesList(hasFeatures);
        report.setHasUsageInstructions(hasUsage);
        report.setHasApiDocumentation(hasApiDocs);
        report.setHasContributionGuidelines(hasContrib);

        List<String> missing = new ArrayList<>();
        int score = exists ? 15 : 0;
        if (hasDesc) score += 15; else missing.add("Project Description & Overview");
        if (hasInstall) score += 15; else missing.add("Installation & Setup Guide");
        if (hasTech) score += 10; else missing.add("Technology Stack");
        if (hasScreenshots) score += 10; else missing.add("Screenshots / Demo Visuals");
        if (hasFeatures) score += 10; else missing.add("Key Features List");
        if (hasUsage) score += 10; else missing.add("Usage Instructions");
        if (hasApiDocs) score += 10; else missing.add("API Documentation");
        if (hasContrib) score += 5; else missing.add("Contribution Guidelines");

        report.setReadmeQualityScore(Math.min(100, score));
        report.setMissingSections(missing);

        // Generate Tailored Suggestions & Improved Markdown Draft via Gemini AI
        String prompt = buildReadmePrompt(repoName, description, treePaths, exists ? readmeContent : "No README.md currently exists.", missing);
        String aiOutput = callGeminiEngine(prompt);
        parseReadmeAiOutput(report, aiOutput, repoName, description, missing);

        report.setGithubUsername(username);
        report.setRepoName(repoName);
        report.setSafetyNotice("Human-in-the-Loop Safety: This improved README.md draft is generated locally for your review and copy-paste. DevPort never modifies or pushes directly to your GitHub repository without your explicit approval.");
        report.setAnalyzedAt(LocalDateTime.now().toString());

        return readmeRepository.save(report);
    }
    private String buildReadmePrompt(String repoName, String description, List<String> treePaths, String currentReadme, List<String> missing) {
        List<String> sampleFiles = treePaths.size() > 25 ? treePaths.subList(0, 25) : treePaths;
        return "You are a Staff Technical Writer & Software Architect.\n" +
               "Repository: " + repoName + "\n" +
               "Description: " + description + "\n" +
               "Repository File Structure Sample: " + sampleFiles + "\n" +
               "Missing README Sections: " + missing + "\n" +
               "Current README Content:\n" + (currentReadme.length() > 1200 ? currentReadme.substring(0, 1200) : currentReadme) + "\n\n" +
               "=== OUTPUT FORMAT ===\n" +
               "Return exactly 2 sections separated by '===DRAFT_START===':\n" +
               "Part 1: 3 actionable documentation improvement suggestions separated by ';;' (plain text, no bullets).\n" +
               "===DRAFT_START===\n" +
               "Part 2: A complete, clean, production-ready README.md Markdown draft grounded strictly in the repository's actual file paths and description (include Project Overview, Tech Stack, Key Features, Installation & Setup, Usage, API Endpoints if applicable, and Contribution Guidelines).";
    }

    private void parseReadmeAiOutput(ReadmeAnalysisReport report, String rawText, String repoName, String description, List<String> missing) {
        String[] parts = rawText.split("===DRAFT_START===");

        List<String> suggestions = new ArrayList<>();
        if (parts.length > 0 && !parts[0].trim().isEmpty()) {
            for (String s : parts[0].trim().split(";;")) {
                if (!s.trim().isEmpty()) suggestions.add(s.trim());
            }
        }
        if (suggestions.isEmpty()) {
            if (!missing.isEmpty()) suggestions.add("Add missing sections: " + String.join(", ", missing) + ".");
            suggestions.add("Include clear step-by-step local setup and environment variable instructions.");
            suggestions.add("Add architectural diagrams or UI screenshots to improve recruiter engagement.");
        }
        report.setImprovementSuggestions(suggestions);

        if (parts.length > 1 && !parts[1].trim().isEmpty()) {
            report.setGeneratedImprovedDraft(parts[1].trim());
        } else {
            report.setGeneratedImprovedDraft("# " + repoName + "\n\n" + description + "\n\n## Installation\n```bash\ngit clone <repo-url>\n```\n\n## Usage\nRefer to source modules for execution instructions.");
        }
    }

    private String fetchFileText(String username, String repoName, String filePath, HttpEntity<String> entity) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/contents/" + filePath;
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = res.getBody();
            if (body != null && body.containsKey("content")) {
                String base64 = (String) body.get("content");
                return new String(Base64.getMimeDecoder().decode(base64), StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
        }
        return null;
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
            logger.error("Gemini API error in ReadmeAnalyzerService: {}", e.getMessage());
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
