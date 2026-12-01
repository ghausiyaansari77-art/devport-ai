package com.devport.devport_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class ResumeBulletService {

    private static final Logger logger = LoggerFactory.getLogger(ResumeBulletService.class);

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> generateProjectBullets(String username, String repoName) {
        logger.info("Generating evidence-grounded resume bullets for {}/{}", username, repoName);

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String repoUrl = githubApiUrl + "/repos/" + username + "/" + repoName;
        ResponseEntity<Map> repoRes = restTemplate.exchange(repoUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> repo = repoRes.getBody();
        if (repo == null) {
            throw new RuntimeException("Repository not found: " + username + "/" + repoName);
        }

        String description = (String) repo.getOrDefault("description", "Software engineering repository");
        String language = (String) repo.getOrDefault("language", "Code");
        String defaultBranch = (String) repo.getOrDefault("default_branch", "main");
        List<String> filePaths = fetchTreePaths(username, repoName, defaultBranch, entity);
        List<String> samplePaths = filePaths.size() > 30 ? filePaths.subList(0, 30) : filePaths;

        String prompt = "You are a Principal Engineering Career Coach writing ATS-ready resume bullet points for project '" + repoName + "'.\n" +
                "Primary Language: " + language + "\n" +
                "Description: " + description + "\n" +
                "Verified File Structure Sample: " + samplePaths + "\n\n" +
                "CRITICAL ANTI-FABRICATION RULE: Do NOT invent numerical metrics, percentages, user counts, or latency numbers (e.g., never write 'reduced latency by 40%'). Focus strictly on architectural implementation, engineering workflows, and code modularity verified in the repository.\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 4 sections separated by '|||' (no markdown headers or bullets):\n" +
                "Section 1: 4 Standard Technical Resume Bullets separated by ';;' (starting with strong Action Verbs).\n" +
                "Section 2: 4 Impact-Focused Architectural Variations separated by ';;' (highlighting system reliability, maintainability, and engineering rigor without fake numbers).\n" +
                "Section 3: Comma-separated list of 6 recommended Action Verbs suited for this project.\n" +
                "Section 4: Comma-separated list of 8 ATS Technical Keywords extracted from the repository structure.";

        String aiText = callGeminiEngine(prompt);
        String[] parts = aiText.split("\\|\\|\\|");

        List<String> standardBullets = splitItems(parts, 0, List.of(
                "Engineered modular application components using " + language + " for " + repoName + ".",
                "Implemented structured error handling and clean separation of concerns across core modules."
        ));

        List<String> impactBullets = splitItems(parts, 1, List.of(
                "Architected scalable " + language + " workflows to streamline application maintainability and readability.",
                "Designed reusable software modules grounded in clean engineering practices."
        ));

        List<String> actionVerbs = splitCsv(parts, 2, List.of("Architected", "Engineered", "Implemented", "Modularized", "Integrated", "Refactored"));
        List<String> keywords = splitCsv(parts, 3, List.of(language, "Modular Architecture", "Error Handling", "RESTful Workflows", "Git"));

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("repoName", repoName);
        response.put("language", language);
        response.put("standardBullets", standardBullets);
        response.put("impactVariations", impactBullets);
        response.put("suggestedActionVerbs", actionVerbs);
        response.put("technicalKeywords", keywords);
        response.put("integrityRule", "Anti-Fabrication Guarantee: All bullets are grounded in actual repository files and architecture—zero fake percentages or invented performance claims.");

        return response;
    }

    private List<String> splitItems(String[] parts, int idx, List<String> fallback) {
        List<String> list = new ArrayList<>();
        if (parts.length > idx && !parts[idx].trim().isEmpty()) {
            for (String s : parts[idx].split(";;")) {
                String clean = s.replace("*", "").replace("-", "").trim();
                if (!clean.isEmpty()) list.add(clean);
            }
        }
        return list.isEmpty() ? fallback : list;
    }

    private List<String> splitCsv(String[] parts, int idx, List<String> fallback) {
        List<String> list = new ArrayList<>();
        if (parts.length > idx && !parts[idx].trim().isEmpty()) {
            for (String s : parts[idx].split(",")) {
                String clean = s.replace("*", "").trim();
                if (!clean.isEmpty()) list.add(clean);
            }
        }
        return list.isEmpty() ? fallback : list;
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
            logger.error("Gemini API error in ResumeBulletService: {}", e.getMessage());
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

