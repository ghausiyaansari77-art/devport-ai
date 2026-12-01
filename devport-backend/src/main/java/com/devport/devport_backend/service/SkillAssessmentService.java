package com.devport.devport_backend.service;

import com.devport.devport_backend.model.SkillAssessment;
import com.devport.devport_backend.model.SkillItem;
import com.devport.devport_backend.repository.SkillAssessmentRepository;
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
public class SkillAssessmentService {

    private static final Logger logger = LoggerFactory.getLogger(SkillAssessmentService.class);

    public static final List<String> RADAR_CATEGORIES = List.of(
            "Frontend Development",
            "Backend Development",
            "Programming",
            "Database",
            "DevOps",
            "Problem Solving",
            "Software Engineering"
    );

    @Autowired
    private SkillAssessmentRepository assessmentRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "skillAssessments", key = "#username.toLowerCase()", unless = "#result == null")
    public SkillAssessment assessDeveloperSkills(String username) {
        logger.info("Executing AI Skill Assessment & Radar Analytics for user: {}", username);
        return runMultiRepoSkillAssessment(username);
    }

    @CacheEvict(value = "skillAssessments", key = "#username.toLowerCase()")
    public SkillAssessment refreshSkillAssessment(String username) {
        logger.info("Re-assessing skills & recording historical delta for user: {}", username);
        return runMultiRepoSkillAssessment(username);
    }

    private SkillAssessment runMultiRepoSkillAssessment(String username) {
        Optional<SkillAssessment> existingOpt = assessmentRepository.findByGithubUsernameIgnoreCase(username);
        SkillAssessment assessment = existingOpt.orElse(new SkillAssessment());

        // Preserve Previous Assessment Scores for Historical Progress Comparison
        Map<String, Integer> oldSkillScores = new HashMap<>();
        Map<String, Integer> oldRadarScores = new LinkedHashMap<>();
        if (existingOpt.isPresent()) {
            assessment.setAssessmentRunCount(existingOpt.get().getAssessmentRunCount() + 1);
            for (SkillItem oldItem : existingOpt.get().getSkills()) {
                oldSkillScores.put(oldItem.getSkillName().toLowerCase(), oldItem.getEstimatedScore());
            }
            oldRadarScores.putAll(existingOpt.get().getRadarCategoryScores());
        } else {
            assessment.setAssessmentRunCount(1);
        }

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=12";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> rawRepos = reposRes.getBody();

        if (rawRepos == null) {
            throw new RuntimeException("Unable to fetch repositories for user: " + username);
        }

        StringBuilder evidenceBuilder = new StringBuilder();
        int scannedCount = 0;

        for (Map<String, Object> repo : rawRepos) {
            if (Boolean.TRUE.equals(repo.get("fork"))) continue;
            if (scannedCount >= 8) break;

            String repoName = (String) repo.get("name");
            String desc = (String) repo.getOrDefault("description", "No description");
            String lang = (String) repo.getOrDefault("language", "Unknown");
            String branch = (String) repo.getOrDefault("default_branch", "main");

            evidenceBuilder.append("\n--- Repository: ").append(repoName).append(" ---\n");
            evidenceBuilder.append("Primary Language: ").append(lang).append(" | Description: ").append(desc).append("\n");

            List<String> paths = fetchTreePaths(username, repoName, branch, entity);
            List<String> notableFiles = new ArrayList<>();
            String configFileToRead = null;

            for (String p : paths) {
                String lower = p.toLowerCase();
                if (lower.contains("dockerfile") || lower.contains(".github/workflows") ||
                    lower.contains("controller") || lower.contains("service") || lower.contains("component") ||
                    lower.contains("test") || lower.endsWith(".sql") || lower.contains("dsa") || lower.contains("leetcode")) {
                    if (notableFiles.size() < 15) notableFiles.add(p);
                }
                if (configFileToRead == null && (lower.equals("pom.xml") || lower.equals("package.json") || lower.equals("requirements.txt"))) {
                    configFileToRead = p;
                }
            }

            if (!notableFiles.isEmpty()) {
                evidenceBuilder.append("Architectural, DSA & DevOps Files: ").append(notableFiles).append("\n");
            }
            if (configFileToRead != null) {
                String snippet = fetchSnippet(username, repoName, configFileToRead, entity, 800);
                evidenceBuilder.append("Dependencies (" + configFileToRead + "): ").append(snippet).append("\n");
            }
            scannedCount++;
        }

        assessment.setGithubUsername(username);
        assessment.setRepositoriesScannedCount(scannedCount);
        assessment.setAssessmentDisclaimer("Note: Skill and Radar scores are evidence-based estimates derived from public GitHub repositories, code structure, and dependencies—not a definitive measure of total engineering expertise.");

        String prompt = buildSkillAssessmentPrompt(username, scannedCount, evidenceBuilder.toString());
        String aiResponse = callGeminiEngine(prompt);
        parseAiSkillResponse(assessment, aiResponse, oldSkillScores, oldRadarScores);

        assessment.setAssessedAt(LocalDateTime.now().toString());
        return assessmentRepository.save(assessment);
    }
    private String buildSkillAssessmentPrompt(String username, int repoCount, String evidence) {
        return "You are a Principal Engineering Assessor evaluating a developer's public GitHub portfolio.\n" +
               "CRITICAL RULES:\n" +
               "1. Identify ONLY skills backed by concrete evidence in the repository data below.\n" +
               "2. Classify every skill into one of these EXACT 7 categories: Frontend Development, Backend Development, Programming, Database, DevOps, Problem Solving, Software Engineering.\n" +
               "3. Assign an evidence-based estimated score (0-100) reflecting code depth, project complexity, and multi-repo usage.\n" +
               "4. Assign a Confidence Level: High, Moderate, or Preliminary.\n\n" +
               "Developer: " + username + " | Repositories Scanned: " + repoCount + "\n" +
               "=== COLLECTED REPOSITORY EVIDENCE ===\n" + evidence + "\n\n" +
               "=== STRICT OUTPUT FORMAT ===\n" +
               "Line 1: A 2-sentence objective summary of the developer's technical profile.\n" +
               "Line 2: Separator '###'\n" +
               "Line 3+: One skill per line using exact format: SkillName | Category | Score | Confidence | EvidenceProof\n" +
               "Example:\n" +
               "React | Frontend Development | 78 | High | Verified in package.json and modular UI components\n" +
               "Data Structures & Algorithms | Problem Solving | 75 | Moderate | Verified in dsa-practice repository\n" +
               "Do not include markdown formatting or bullets.";
    }

    private void parseAiSkillResponse(SkillAssessment assessment, String rawText,
                                      Map<String, Integer> oldSkillScores, Map<String, Integer> oldRadarScores) {
        String[] mainParts = rawText.split("###");
        assessment.setOverallEngineeringSummary(mainParts.length > 0 && !mainParts[0].trim().isEmpty()
                ? mainParts[0].trim()
                : "Evidence-based technical skill profile synthesized from public GitHub repositories.");

        List<SkillItem> parsedSkills = new ArrayList<>();
        Map<String, List<Integer>> categoryScoresBucket = new LinkedHashMap<>();
        for (String cat : RADAR_CATEGORIES) {
            categoryScoresBucket.put(cat, new ArrayList<>());
        }

        if (mainParts.length > 1) {
            String[] lines = mainParts[1].trim().split("\n");
            for (String line : lines) {
                String cleanLine = line.replace("*", "").replace("-", "").trim();
                String[] cols = cleanLine.split("\\|");
                if (cols.length >= 5) {
                    try {
                        String name = cols[0].trim();
                        String rawCat = cols[1].trim();
                        String matchedCat = normalizeCategory(rawCat);
                        int score = Integer.parseInt(cols[2].trim().replaceAll("[^0-9]", ""));
                        score = Math.min(100, Math.max(15, score));

                        String proficiency = computeProficiencyTier(score);
                        Integer prevScore = oldSkillScores.get(name.toLowerCase());
                        Integer delta = (prevScore != null) ? (score - prevScore) : null;

                        String confidence = cols[3].trim();
                        String proof = cols[4].trim();

                        parsedSkills.add(new SkillItem(name, matchedCat, score, proficiency, prevScore, delta, confidence, proof));
                        categoryScoresBucket.get(matchedCat).add(score);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        parsedSkills.sort((a, b) -> Integer.compare(b.getEstimatedScore(), a.getEstimatedScore()));
        assessment.setSkills(parsedSkills);

        // Compute 7-Axis Radar Category Scores
        Map<String, Integer> currentRadar = new LinkedHashMap<>();
        for (String cat : RADAR_CATEGORIES) {
            List<Integer> scores = categoryScoresBucket.get(cat);
            if (scores != null && !scores.isEmpty()) {
                int avg = (int) Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
                currentRadar.put(cat, avg);
            } else {
                // Baseline minimum if no direct evidence found in category
                currentRadar.put(cat, 25);
            }
        }
        assessment.setRadarCategoryScores(currentRadar);
        assessment.setPreviousRadarScores(oldRadarScores);
    }

    private String normalizeCategory(String rawCat) {
        String lower = rawCat.toLowerCase();
        if (lower.contains("front")) return "Frontend Development";
        if (lower.contains("back")) return "Backend Development";
        if (lower.contains("data") && lower.contains("base")) return "Database";
        if (lower.contains("devops") || lower.contains("cloud") || lower.contains("ci")) return "DevOps";
        if (lower.contains("problem") || lower.contains("dsa") || lower.contains("algo")) return "Problem Solving";
        if (lower.contains("arch") || lower.contains("software") || lower.contains("system")) return "Software Engineering";
        return "Programming";
    }

    private String computeProficiencyTier(int score) {
        if (score >= 75) return "Advanced";
        if (score >= 50) return "Intermediate";
        return "Beginner";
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
            logger.error("Gemini API error in SkillAssessmentService: {}", e.getMessage());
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
