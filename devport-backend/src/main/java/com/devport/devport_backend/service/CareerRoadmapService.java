package com.devport.devport_backend.service;

import com.devport.devport_backend.model.CareerRoadmapPlan;
import com.devport.devport_backend.repository.CareerRoadmapRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CareerRoadmapService {

    private static final Logger logger = LoggerFactory.getLogger(CareerRoadmapService.class);

    @Autowired
    private CareerRoadmapRepository roadmapRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public CareerRoadmapPlan getSavedRoadmap(String username) {
        return roadmapRepository.findByGithubUsernameIgnoreCase(username).orElse(null);
    }

    public CareerRoadmapPlan generateCareerRoadmap(String username, String targetRole) {
        logger.info("Generating personalized Career Roadmap for {} -> {}", username, targetRole);

        CareerRoadmapPlan plan = roadmapRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new CareerRoadmapPlan());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=15";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        Set<String> detectedSkills = new LinkedHashSet<>();
        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            if (r.get("language") != null) {
                detectedSkills.add(r.get("language").toString());
            }
        }

        String currentSkillsStr = detectedSkills.isEmpty() ? "Core Programming Fundamentals" : String.join(", ", detectedSkills);

        String prompt = "You are a Principal Engineering Mentor creating a personalized 4-Phase Career Roadmap.\n" +
                "Developer's Current Verified GitHub Skills: " + currentSkillsStr + "\n" +
                "Target Career Role: " + targetRole + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 2 main blocks separated by '|||':\n" +
                "Block 1: 4 learning phases separated by ';;'. Each phase MUST use exact format:\n" +
                "Phase Title :: Topic 1, Topic 2, Topic 3, Topic 4 :: Recommended Capstone Project :: Official Doc URL\n" +
                "Example:\n" +
                "Phase 1 - Core Foundations :: Async Patterns, Error Handling, Modular Architecture, Unit Testing :: Build a CLI Task Engine :: https://mozilla.org\n" +
                "Block 2: 4 actionable Weekly Learning Goals separated by ';;'.\n" +
                "Do not include markdown formatting or bullets.";

        String aiText = callGeminiEngine(prompt);
        String[] blocks = aiText.split("\\|\\|\\|");

               List<String> blockList = Arrays.asList(blocks);
        List<String> phasesList = new ArrayList<>();
        if (!blockList.isEmpty() && !blockList.get(0).trim().isEmpty()) {
            for (String p : blockList.get(0).trim().split(";;")) {
                if (p.contains("::")) phasesList.add(p.replace("*", "").trim());
            }
        }
        if (phasesList.isEmpty()) {
            phasesList.add("Phase 1 - Core Language Mastery :: Asynchronous Programming, Memory & Data Structures, Clean Code Patterns, Unit Testing :: Build a Modular Task Engine :: https://roadmap.sh");
            phasesList.add("Phase 2 - Backend & API Engineering :: RESTful API Design, Authentication & JWT, Validation, Exception Handling :: Build a Multi-User REST Service :: https://spring.io");
            phasesList.add("Phase 3 - Database & Caching :: Relational Schema Design, Indexing & Query Tuning, Redis Caching, Transactions :: Build an Analytics Data Store :: https://postgresql.org");
            phasesList.add("Phase 4 - Production & System Design :: Docker Containerization, CI/CD Pipelines, Rate Limiting, Observability :: Deploy a Full-Stack Cloud App :: https://docker.com");
        }

        List<String> goalsList = new ArrayList<>();
        if (blockList.size() > 1 && !blockList.get(1).trim().isEmpty()) {
            for (String g : blockList.get(1).trim().split(";;")) {
                String clean = g.replace("*", "").replace("-", "").trim();
                if (!clean.isEmpty()) goalsList.add(clean);
            }
        }

        if (goalsList.isEmpty()) {
            goalsList.add("Week 1-2: Complete Phase 1 topics and add unit tests to an existing GitHub repo.");
            goalsList.add("Week 3-4: Build and document a REST API backend with PostgreSQL persistence.");
            goalsList.add("Week 5-6: Containerize your flagship project with Docker and publish architecture diagrams.");
        }

        plan.setGithubUsername(username);
        plan.setTargetCareerRole(targetRole);
        plan.setCurrentSkillsSummary(currentSkillsStr);
        plan.setPhases(phasesList);
        plan.setWeeklyLearningGoals(goalsList);
        plan.setCompletedTopics(new ArrayList<>()); // Reset checklist on new roadmap generation
        plan.setUpdatedAt(LocalDateTime.now().toString());

        return roadmapRepository.save(plan);
    }

    public CareerRoadmapPlan toggleTopicCompletion(String username, String topicName) {
        CareerRoadmapPlan plan = roadmapRepository.findByGithubUsernameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("No roadmap found for user: " + username));

        List<String> completed = plan.getCompletedTopics();
        if (completed.contains(topicName)) {
            completed.remove(topicName);
        } else {
            completed.add(topicName);
        }
        plan.setCompletedTopics(completed);
        plan.setUpdatedAt(LocalDateTime.now().toString());
        return roadmapRepository.save(plan);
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
            logger.error("Gemini API error in CareerRoadmapService: {}", e.getMessage());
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
