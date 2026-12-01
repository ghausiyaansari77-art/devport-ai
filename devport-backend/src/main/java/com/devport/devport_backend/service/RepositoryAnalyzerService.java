package com.devport.devport_backend.service;

import com.devport.devport_backend.model.RepositoryAnalysis;
import com.devport.devport_backend.repository.RepositoryAnalysisRepository;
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
public class RepositoryAnalyzerService {

    private static final Logger logger = LoggerFactory.getLogger(RepositoryAnalyzerService.class);

    @Autowired
    private RepositoryAnalysisRepository analysisRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
       @Cacheable(value = "userReposList", key = "#username.toLowerCase()", unless = "#result == null || #result.isEmpty()")
    public List<Map<String, Object>> getUserRepositories(String username) {
        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        // Fetch already audited repos from PostgreSQL to mark them in UI
        List<RepositoryAnalysis> existingAudits = analysisRepository.findByGithubUsernameIgnoreCase(username);
        Map<String, Integer> auditedScores = new HashMap<>();
        for (RepositoryAnalysis audit : existingAudits) {
            auditedScores.put(audit.getRepoName().toLowerCase(), audit.getEngineeringScore());
        }

        String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=20";
        ResponseEntity<List> response = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> rawRepos = response.getBody();

        List<Map<String, Object>> cleanRepos = new ArrayList<>();
        if (rawRepos != null) {
            for (Map<String, Object> repo : rawRepos) {
                if (Boolean.TRUE.equals(repo.get("fork"))) continue;

                String name = (String) repo.get("name");
                Map<String, Object> item = new HashMap<>();
                item.put("name", name);
                item.put("description", repo.getOrDefault("description", "No description provided."));
                item.put("language", repo.getOrDefault("language", "Unknown"));
                item.put("stars", repo.getOrDefault("stargazers_count", 0));
                item.put("forks", repo.getOrDefault("forks_count", 0));
                item.put("updatedAt", repo.get("updated_at"));
                item.put("htmlUrl", repo.get("html_url"));
                
                // Add Audit Status Flag & Score
                boolean isAudited = auditedScores.containsKey(name.toLowerCase());
                item.put("isAudited", isAudited);
                item.put("engineeringScore", isAudited ? auditedScores.get(name.toLowerCase()) : null);
                
                cleanRepos.add(item);
            }
        }
        return cleanRepos;
    }

    @Cacheable(value = "repoAnalyses", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()", unless = "#result == null")
    public RepositoryAnalysis analyzeRepository(String username, String repoName) {
        logger.info("Starting deep evidence-based analysis for {}/{}", username, repoName);
        return executeDeepAnalysis(username, repoName);
    }

    @CacheEvict(value = "repoAnalyses", key = "#username.toLowerCase() + '_' + #repoName.toLowerCase()")
    public RepositoryAnalysis refreshRepositoryAnalysis(String username, String repoName) {
        logger.info("Evicting cache and re-analyzing {}/{}", username, repoName);
        return executeDeepAnalysis(username, repoName);
    }
    private RepositoryAnalysis executeDeepAnalysis(String username, String repoName) {
        RepositoryAnalysis analysis = analysisRepository
                .findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(username, repoName)
                .orElse(new RepositoryAnalysis());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String repoUrl = githubApiUrl + "/repos/" + username + "/" + repoName;
        ResponseEntity<Map> repoRes = restTemplate.exchange(repoUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> repoData = repoRes.getBody();

        if (repoData == null) {
            throw new RuntimeException("Repository not found: " + username + "/" + repoName);
        }

        analysis.setGithubUsername(username);
        analysis.setRepoName((String) repoData.get("name"));
        analysis.setDescription((String) repoData.getOrDefault("description", "No repository description provided."));
        analysis.setHtmlUrl((String) repoData.get("html_url"));
        analysis.setPrimaryLanguage((String) repoData.getOrDefault("language", "Multiple / Config"));
        analysis.setStarsCount((Integer) repoData.getOrDefault("stargazers_count", 0));
        analysis.setForksCount((Integer) repoData.getOrDefault("forks_count", 0));
        String updatedAt = (String) repoData.get("updated_at");
        analysis.setLastUpdated(updatedAt != null && updatedAt.length() >= 10 ? updatedAt.substring(0, 10) : "Unknown");

        String defaultBranch = (String) repoData.getOrDefault("default_branch", "main");
        Map<String, Integer> languagesMap = fetchLanguages(username, repoName, entity);

        // Scan Full File Tree for Config, Tests, README & Core Source Code File
        List<String> filePaths = fetchRepositoryFileTree(username, repoName, defaultBranch, entity);
        boolean hasReadme = false;
        boolean hasTests = false;
        String configFile = null;
        String sourceCodeFile = null;

        List<String> keyDirectories = new ArrayList<>();
        for (String path : filePaths) {
            String lower = path.toLowerCase();
            if (lower.endsWith("readme.md")) hasReadme = true;
            if (lower.contains("test/") || lower.contains("__tests__") || lower.endsWith("test.java") || lower.endsWith(".spec.js") || lower.endsWith(".test.js")) {
                hasTests = true;
            }
            if (lower.equals("pom.xml") || lower.endsWith("/pom.xml")) configFile = path;
            else if (configFile == null && (lower.equals("package.json") || lower.endsWith("/package.json"))) configFile = path;
            else if (configFile == null && (lower.equals("requirements.txt") || lower.equals("build.gradle"))) configFile = path;

            // Pick a primary source code file to inspect actual code quality
            if (sourceCodeFile == null && isInspectableSourceFile(lower)) {
                sourceCodeFile = path;
            }
                        if (path.contains("/") && keyDirectories.size() < 25) {
                keyDirectories.add(path);
            }
        }

        analysis.setHasReadme(hasReadme);
        analysis.setHasTests(hasTests);
        analysis.setHasConfigFiles(configFile != null);
        analysis.setDetectedConfigFile(configFile != null ? configFile : "None detected");
        analysis.setInspectedSourceFile(sourceCodeFile != null ? sourceCodeFile : "None inspected");

        // Compute Objective Engineering Score (0-100)
        int engScore = 20;
        if (hasReadme) engScore += 25;
        if (hasTests) engScore += 25;
        if (configFile != null) engScore += 15;
        if (sourceCodeFile != null) engScore += 10;
        if (analysis.getDescription() != null && !analysis.getDescription().startsWith("No ")) engScore += 5;
        analysis.setEngineeringScore(Math.min(100, engScore));

        // Read Snippets from README, Config & Actual Source Code
        String readmeSnippet = hasReadme ? fetchFileContentSnippet(username, repoName, "README.md", entity, 1000) : "No README.md found.";
        String configSnippet = configFile != null ? fetchFileContentSnippet(username, repoName, configFile, entity, 1200) : "No dependency config found.";
        String sourceSnippet = sourceCodeFile != null ? fetchFileContentSnippet(username, repoName, sourceCodeFile, entity, 1200) : "No source file inspected.";

        String prompt = buildGroundedPrompt(analysis, languagesMap, keyDirectories, readmeSnippet, configSnippet, sourceSnippet);
        String aiRawResponse = callGeminiEngine(prompt);
        parseAndPopulateAiResponse(analysis, aiRawResponse, languagesMap);

        analysis.setAnalyzedAt(LocalDateTime.now().toString());
        return analysisRepository.save(analysis);
    }

    private boolean isInspectableSourceFile(String lowerPath) {
        if (lowerPath.contains("node_modules") || lowerPath.contains("target/") || lowerPath.contains(".min.")) return false;
        return lowerPath.endsWith(".java") || lowerPath.endsWith(".jsx") || lowerPath.endsWith(".tsx") ||
               lowerPath.endsWith(".py") || lowerPath.endsWith(".js") || lowerPath.endsWith(".ts") ||
               lowerPath.endsWith(".go") || lowerPath.endsWith(".cpp") || lowerPath.endsWith(".c");
    }
          private Map<String, Integer> fetchLanguages(String username, String repoName, HttpEntity<String> entity) {

        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/languages";
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return res.getBody() != null ? res.getBody() : Collections.emptyMap();
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private List<String> fetchRepositoryFileTree(String username, String repoName, String branch, HttpEntity<String> entity) {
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

    private String fetchFileContentSnippet(String username, String repoName, String filePath, HttpEntity<String> entity, int maxChars) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/contents/" + filePath;
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = res.getBody();
            if (body != null && body.containsKey("content")) {
                String base64Content = (String) body.get("content");
                byte[] decodedBytes = Base64.getMimeDecoder().decode(base64Content);
                String text = new String(decodedBytes, StandardCharsets.UTF_8);
                return text.length() > maxChars ? text.substring(0, maxChars) + "..." : text;
            }
        } catch (Exception e) {
            logger.debug("File content unavailable for {}: {}", filePath, e.getMessage());
        }
        return "Content unavailable.";
    }

    private String buildGroundedPrompt(RepositoryAnalysis analysis, Map<String, Integer> languages,
                                       List<String> filePaths, String readme, String configContent, String sourceContent) {
        return "You are a Principal Software Architect auditing a GitHub repository. " +
               "CRITICAL RULE: Base your analysis STRICTLY on the verified evidence below. Do NOT guess from the repository name.\n\n" +
               "=== VERIFIED EVIDENCE ===\n" +
               "Repository: " + analysis.getRepoName() + "\n" +
               "Description: " + analysis.getDescription() + "\n" +
               "Languages (Bytes): " + languages.toString() + "\n" +
               "Has README.md: " + analysis.isHasReadme() + " | Has Tests: " + analysis.isHasTests() + "\n" +
               "Config File: " + analysis.getDetectedConfigFile() + "\n" +
               "Sample File Paths: " + filePaths.toString() + "\n" +
               "README Snippet:\n" + readme + "\n\n" +
               "Config Snippet:\n" + configContent + "\n\n" +
               "Actual Source Code Snippet (" + analysis.getInspectedSourceFile() + "):\n" + sourceContent + "\n\n" +
               "=== OUTPUT FORMAT ===\n" +
               "Return exactly 4 sections separated by '|||' (no markdown headers):\n" +
               "Section 1: 2-3 sentence Project Overview grounded in actual files, README, and source code.\n" +
               "Section 2: Comma-separated list of verified Technologies & Dependencies found in evidence.\n" +
               "Section 3: 3 concrete Architecture & Code Quality Observations separated by ';;' referencing actual folders or code patterns.\n" +
               "Section 4: 3 actionable Engineering Improvement Suggestions separated by ';;'.\n";
    }

        private void parseAndPopulateAiResponse(RepositoryAnalysis analysis, String rawResponse, Map<String, Integer> languagesMap) {
        String[] sections = rawResponse.split("\\|\\|\\|");

        analysis.setAiProjectOverview(sections.length > 0 && !sections[0].trim().isEmpty()
                ? sections[0].trim()
                : "Software engineering repository built with " + analysis.getPrimaryLanguage() + ".");

        List<String> techList = new ArrayList<>();
        if (sections.length > 1 && !sections[1].trim().isEmpty()) {
            for (String tech : sections[1].split(",")) {
                if (!tech.trim().isEmpty()) techList.add(tech.trim());
            }
        }
        if (techList.isEmpty()) techList.addAll(languagesMap.keySet());
        analysis.setTechnologyStack(techList);

        List<String> archList = new ArrayList<>();
        if (sections.length > 2 && !sections[2].trim().isEmpty()) {
            for (String obs : sections[2].split(";;")) {
                if (!obs.trim().isEmpty()) archList.add(obs.trim());
            }
        }
        if (archList.isEmpty()) archList.add("Standard repository structure organized under " + analysis.getPrimaryLanguage() + ".");
        analysis.setArchitectureObservations(archList);

        List<String> impList = new ArrayList<>();
        if (sections.length > 3 && !sections[3].trim().isEmpty()) {
            for (String sug : sections[3].split(";;")) {
                if (!sug.trim().isEmpty()) impList.add(sug.trim());
            }
        }
        if (impList.isEmpty()) {
            if (!analysis.isHasTests()) impList.add("Add automated unit and integration test suites.");
            if (!analysis.isHasReadme()) impList.add("Add a detailed README.md with architecture and setup instructions.");
        }
        analysis.setImprovementSuggestions(impList);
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
            logger.error("Gemini API error: {}", e.getMessage());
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
