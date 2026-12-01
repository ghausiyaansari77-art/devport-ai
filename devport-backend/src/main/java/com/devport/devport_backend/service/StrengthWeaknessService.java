package com.devport.devport_backend.service;

import com.devport.devport_backend.model.StrengthWeaknessReport;
import com.devport.devport_backend.repository.StrengthWeaknessRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class StrengthWeaknessService {

    private static final Logger logger = LoggerFactory.getLogger(StrengthWeaknessService.class);

    @Autowired
    private StrengthWeaknessRepository reportRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "strengthWeaknessReports", key = "#username.toLowerCase()", unless = "#result == null")
    public StrengthWeaknessReport analyzeStrengthsAndWeaknesses(String username) {
        logger.info("Synthesizing holistic Strength & Weakness report for: {}", username);
        return executeHolisticEvaluation(username);
    }

    @CacheEvict(value = "strengthWeaknessReports", key = "#username.toLowerCase()")
    public StrengthWeaknessReport refreshStrengthsAndWeaknesses(String username) {
        logger.info("Refreshing holistic Strength & Weakness report for: {}", username);
        return executeHolisticEvaluation(username);
    }

    private StrengthWeaknessReport executeHolisticEvaluation(String username) {
        StrengthWeaknessReport report = reportRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new StrengthWeaknessReport());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=15";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        List<String> repoSummaries = new ArrayList<>();
        Set<String> languagesUsed = new LinkedHashSet<>();
        int reposWithDesc = 0;

        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            String name = (String) r.get("name");
            String lang = (String) r.get("language");
            String desc = (String) r.get("description");
            int stars = (Integer) r.getOrDefault("stargazers_count", 0);

            if (lang != null) languagesUsed.add(lang);
            if (desc != null && !desc.isBlank()) reposWithDesc++;
            repoSummaries.add(name + " [" + (lang != null ? lang : "Config") + ", Stars:" + stars + "] - " + (desc != null ? desc : "No description"));
        }

        String prompt = "You are a Principal Engineering Mentor evaluating developer '" + username + "'.\n" +
                "Languages Detected: " + languagesUsed + "\n" +
                "Repositories with Descriptions: " + reposWithDesc + " of " + repoSummaries.size() + "\n" +
                "Portfolio Repositories:\n" + String.join("\n", repoSummaries) + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 5 sections separated by '|||' (no markdown headers or bullets):\n" +
                "Section 1: Developer Archetype title (e.g., Full-Stack Web Developer, Systems & Low-Level Engineer, AI & Backend Builder)\n" +
                "Section 2: 2-sentence Executive Summary of the developer's portfolio.\n" +
                "Section 3: 4 concrete Strengths separated by ';;' grounded in actual repositories and languages.\n" +
                "Section 4: 4 concrete Improvement Areas (Weaknesses) separated by ';;' (e.g., automated testing, backend depth, documentation, system design).\n" +
                "Section 5: 3 actionable Next-Step Roadmap items separated by ';;'.";

        String aiText = callGeminiEngine(prompt);
        parseAiResponse(report, aiText, languagesUsed);

        report.setGithubUsername(username);
        report.setAnalyzedAt(LocalDateTime.now().toString());
        return reportRepository.save(report);
    }

    private void parseAiResponse(StrengthWeaknessReport report, String raw, Set<String> langs) {
        String[] parts = raw.split("\\|\\|\\|");

               List<String> archetypeList = splitItems(parts, 0, List.of("Software Developer"));
          report.setPrimaryDeveloperArchetype(archetypeList.get(0));

           List<String> summaryList = splitItems(parts, 1, List.of("Developer with practical project experience across " + String.join(", ", langs) + "."));
          report.setExecutiveSummary(summaryList.get(0));



        report.setStrengths(splitItems(parts, 2, List.of("Practical multi-repository project portfolio", "Hands-on experience with " + String.join(", ", langs))));
        report.setImprovementAreas(splitItems(parts, 3, List.of("Automated unit and integration testing coverage", "System design and architectural documentation")));
        report.setPersonalizedActionPlan(splitItems(parts, 4, List.of("Add comprehensive test suites to flagship repositories", "Publish detailed architecture diagrams in project READMEs")));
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
            logger.error("Gemini API error in StrengthWeaknessService: {}", e.getMessage());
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

