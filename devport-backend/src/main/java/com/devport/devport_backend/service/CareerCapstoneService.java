package com.devport.devport_backend.service;

import com.devport.devport_backend.model.*;
import com.devport.devport_backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
public class CareerCapstoneService {

    private static final Logger logger = LoggerFactory.getLogger(CareerCapstoneService.class);

    @Autowired
    private DeveloperProgressRepository progressRepository;

    @Autowired
    private SkillAssessmentRepository skillAssessmentRepository;

    @Autowired
    private CareerRoadmapRepository roadmapRepository;

    @Autowired
    private DeveloperResumeRepository resumeRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    // FEATURE 18: AI Project Recommendation Engine
    public Map<String, Object> recommendPortfolioProjects(String username, String targetFocus) {
        logger.info("Generating tailored Project Recommendations for {} (Focus: {})", username, targetFocus);

        List<String> repoNames = new ArrayList<>();
        Set<String> currentSkills = fetchGitHubContext(username, repoNames);
        String skillContext = currentSkills.isEmpty() ? "Core Programming" : String.join(", ", currentSkills);

        String prompt = "You are a Principal Software Architect recommending 4 portfolio-grade engineering projects.\n" +
                "Developer's Current Verified Skills: " + skillContext + "\n" +
                "Existing Repositories: " + repoNames + "\n" +
                "Target Career Focus: " + targetFocus + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 4 projects separated by '|||' (no markdown headers or bullets).\n" +
                "Each project MUST follow this exact 5-part format separated by '::':\n" +
                "Project Title :: Difficulty (Beginner / Intermediate / Advanced) :: Required Technologies (comma-separated) :: Learning Objectives (1 crisp sentence) :: Milestone 1; Milestone 2; Milestone 3\n";

        String aiText = callGeminiEngine(prompt);
        List<Map<String, Object>> projects = new ArrayList<>();

                for (String block : aiText.split("\\|\\|\\|")) {
            List<String> colList = Arrays.asList(block.split("::"));
            if (colList.size() >= 5) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("title", colList.get(0).replace("*", "").trim());
                p.put("difficulty", colList.get(1).trim());
                p.put("technologies", Arrays.stream(colList.get(2).split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
                p.put("learningObjectives", colList.get(3).trim());
                p.put("milestones", Arrays.stream(colList.get(4).split(";")).map(String::trim).filter(s -> !s.isEmpty()).toList());
                projects.add(p);
            }
        }


        if (projects.isEmpty()) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("title", "Real-Time Developer Analytics & API Gateway");
            fallback.put("difficulty", "Intermediate");
            fallback.put("technologies", List.of("React", "Spring Boot", "PostgreSQL", "Redis", "Docker"));
            fallback.put("learningObjectives", "Master distributed caching, RESTful API design, and real-time data visualization.");
            fallback.put("milestones", List.of("Design normalized relational schema", "Implement Redis cache-aside layer", "Build interactive frontend dashboard"));
            projects.add(fallback);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("currentSkills", currentSkills);
        res.put("targetFocus", targetFocus);
        res.put("recommendedProjects", projects);
        return res;
    }
    // FEATURE 19: Developer Progress Tracker
    public Map<String, Object> getDeveloperProgressDashboard(String username) {
        DeveloperProgressRecord record = progressRepository.findByGithubUsernameIgnoreCase(username)
                .orElseGet(() -> {
                    DeveloperProgressRecord fresh = new DeveloperProgressRecord();
                    fresh.setGithubUsername(username);
                    fresh.setCareerMilestones(List.of("Initialized DevPort AI Career Profile :: " + YearMonth.now()));
                    fresh.setUpdatedAt(LocalDateTime.now().toString());
                    return progressRepository.save(fresh);
                });

        // Aggregate real metrics from PostgreSQL across Module 1 & Module 2
        int skillsImprovedCount = 0;
        List<String> skillHistoryHighlights = new ArrayList<>();
        Optional<SkillAssessment> skillOpt = skillAssessmentRepository.findByGithubUsernameIgnoreCase(username);
        if (skillOpt.isPresent()) {
            for (SkillItem item : skillOpt.get().getSkills()) {
                if (item.getScoreDelta() != null && item.getScoreDelta() != 0) {
                    skillsImprovedCount++;
                    String sign = item.getScoreDelta() > 0 ? "+" : "";
                    skillHistoryHighlights.add(item.getSkillName() + ": " + item.getPreviousScore() + " -> " + item.getEstimatedScore() + " (" + sign + item.getScoreDelta() + " pts)");
                } else {
                    skillHistoryHighlights.add(item.getSkillName() + ": " + item.getEstimatedScore() + "/100 (" + item.getProficiencyLevel() + ")");
                }
            }
        }

        int learningGoalsCompleted = 0;
        List<String> completedTopicsList = new ArrayList<>();
        Optional<CareerRoadmapPlan> roadmapOpt = roadmapRepository.findByGithubUsernameIgnoreCase(username);
        if (roadmapOpt.isPresent()) {
            completedTopicsList = roadmapOpt.get().getCompletedTopics();
            learningGoalsCompleted = completedTopicsList.size();
        }

        boolean resumeUpdated = resumeRepository.findByGithubUsernameIgnoreCase(username).isPresent();
        List<String> trackedProjects = record.getTrackedProjects();
        long completedProjectsCount = trackedProjects.stream().filter(p -> p.toLowerCase().contains("completed")).count();

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("skillsImprovedCount", skillsImprovedCount);
        dashboard.put("totalAssessedSkills", skillOpt.map(s -> s.getSkills().size()).orElse(0));
        dashboard.put("projectsAddedCount", trackedProjects.size());
        dashboard.put("projectsCompletedCount", completedProjectsCount);
        dashboard.put("learningGoalsCompleted", learningGoalsCompleted);
        dashboard.put("resumeUpdated", resumeUpdated);
        dashboard.put("skillHistoryHighlights", skillHistoryHighlights);
        dashboard.put("completedTopics", completedTopicsList);
        dashboard.put("trackedProjects", trackedProjects);
        dashboard.put("careerMilestones", record.getCareerMilestones());
        return dashboard;
    }

    public Map<String, Object> addTrackedProject(String username, String title, String techStack) {
        DeveloperProgressRecord record = progressRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new DeveloperProgressRecord());
        record.setGithubUsername(username);

        List<String> list = record.getTrackedProjects();
        String entry = title.trim() + " :: In Progress :: " + techStack.trim();
        list.add(entry);
        record.setTrackedProjects(list);

        List<String> milestones = record.getCareerMilestones();
        milestones.add("Started Project: " + title.trim() + " :: " + YearMonth.now());
        record.setCareerMilestones(milestones);
        record.setUpdatedAt(LocalDateTime.now().toString());

        progressRepository.save(record);
        return getDeveloperProgressDashboard(username);
    }

    public Map<String, Object> toggleProjectStatus(String username, int index) {
        DeveloperProgressRecord record = progressRepository.findByGithubUsernameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Progress record not found."));

        List<String> list = record.getTrackedProjects();
        if (index >= 0 && list.size() > index) {
            String current = list.get(index);
            if (current.contains(":: In Progress ::")) {
                list.set(index, current.replace(":: In Progress ::", ":: Completed ::"));
            } else {
                list.set(index, current.replace(":: Completed ::", ":: In Progress ::"));
            }
            record.setTrackedProjects(list);
            record.setUpdatedAt(LocalDateTime.now().toString());
            progressRepository.save(record);
        }
        return getDeveloperProgressDashboard(username);
    }

    public Map<String, Object> addCareerMilestone(String username, String milestoneText) {
        DeveloperProgressRecord record = progressRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new DeveloperProgressRecord());
        record.setGithubUsername(username);

        List<String> milestones = record.getCareerMilestones();
        milestones.add(milestoneText.trim() + " :: " + YearMonth.now());
        record.setCareerMilestones(milestones);
        record.setUpdatedAt(LocalDateTime.now().toString());

        progressRepository.save(record);
        return getDeveloperProgressDashboard(username);
    }

    // FEATURE 20: Context-Aware AI Career Coach
    public Map<String, String> askCareerCoach(String username, String userQuestion) {
        logger.info("AI Career Coach answering question for {}: {}", username, userQuestion);

        List<String> repoNames = new ArrayList<>();
        Set<String> languages = fetchGitHubContext(username, repoNames);

        String skillSummary = skillAssessmentRepository.findByGithubUsernameIgnoreCase(username)
                .map(SkillAssessment::getOverallEngineeringSummary)
                .orElse("Languages detected on GitHub: " + languages);

        String roadmapTarget = roadmapRepository.findByGithubUsernameIgnoreCase(username)
                .map(CareerRoadmapPlan::getTargetCareerRole)
                .orElse("Full Stack / Software Engineer");

        String prompt = "You are a dedicated Personal AI Career Coach & Principal Engineering Mentor advising developer '@" + username + "'.\n" +
                "=== DEVELOPER'S REAL PROFILE CONTEXT ===\n" +
                "Verified GitHub Languages: " + languages + "\n" +
                "Public Repositories: " + repoNames + "\n" +
                "Engineering Profile Summary: " + skillSummary + "\n" +
                "Target Career Goal: " + roadmapTarget + "\n\n" +
                "=== DEVELOPER'S QUESTION ===\n" + userQuestion + "\n\n" +
                "=== COACHING INSTRUCTIONS ===\n" +
                "1. Give a practical, structured, high-impact answer (3-5 concise bullet points or short paragraphs).\n" +
                "2. Directly reference the developer's ACTUAL GitHub repositories or languages above so the advice feels 100% tailored.\n" +
                "3. Keep tone encouraging, direct, and actionable for technical hiring and FAANG/product-company readiness.";

        String reply = callGeminiEngine(prompt);
        if (reply.isBlank()) {
            reply = "Based on your GitHub repositories (" + String.join(", ", repoNames) + "), focus on adding automated unit tests, documenting system architecture in your READMEs, and building one full-stack production project with PostgreSQL and Redis caching.";
        }

        return Map.of(
                "question", userQuestion,
                "coachResponse", reply,
                "contextUsed", "Grounded in @" + username + "'s " + repoNames.size() + " repositories & verified stack (" + String.join(", ", languages) + ")"
        );
    }

    private Set<String> fetchGitHubContext(String username, List<String> repoNamesOut) {
        Set<String> langs = new LinkedHashSet<>();
        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=12";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            List<Map<String, Object>> repos = res.getBody() != null ? res.getBody() : Collections.emptyList();
            for (Map<String, Object> r : repos) {
                if (Boolean.TRUE.equals(r.get("fork"))) continue;
                repoNamesOut.add((String) r.get("name"));
                if (r.get("language") != null) langs.add(r.get("language").toString());
            }
        } catch (Exception ignored) {
        }
        return langs;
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
            logger.error("Gemini API error in CareerCapstoneService: {}", e.getMessage());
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

