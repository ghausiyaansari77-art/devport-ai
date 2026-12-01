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

import java.util.*;

@Service
public class RecruiterEvaluationService {

    private static final Logger logger = LoggerFactory.getLogger(RecruiterEvaluationService.class);

    @Autowired
    private SkillAssessmentRepository skillRepository;

    @Autowired
    private GitHubHealthRepository healthRepository;

    @Autowired
    private DeveloperResumeRepository resumeRepository;

    @Autowired
    private CandidateDiscoveryRepository discoveryRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    // FEATURE 25: Configurable & Explainable Candidate Match Score
    public Map<String, Object> evaluateConfigurableCandidateMatch(
            String username, String jobRole, String requiredSkillsCsv,
            int skillWeight, int projectWeight, int evidenceWeight, int docWeight) {

        logger.info("Computing Configurable Match Score for @{} against role: {}", username, jobRole);

        // Normalize weights so they always sum cleanly to 100%
        int totalWeight = skillWeight + projectWeight + evidenceWeight + docWeight;
        if (totalWeight == 0) {
            skillWeight = 40;
            projectWeight = 25;
            evidenceWeight = 20;
            docWeight = 15;
            totalWeight = 100;
        }
        double wSkill = (double) skillWeight / totalWeight;
        double wProj = (double) projectWeight / totalWeight;
        double wEvid = (double) evidenceWeight / totalWeight;
        double wDoc = (double) docWeight / totalWeight;

        // Gather verified skills and evidence links from PostgreSQL + GitHub
        Set<String> candidateSkillsLower = new HashSet<>();
        List<String> evidenceLinks = new ArrayList<>();
        int avgVerifiedSkillScore = 65;

        Optional<SkillAssessment> skillOpt = skillRepository.findByGithubUsernameIgnoreCase(username);
        if (skillOpt.isPresent()) {
            List<SkillItem> items = skillOpt.get().getSkills();
            int sum = 0;
            for (SkillItem item : items) {
                candidateSkillsLower.add(item.getSkillName().toLowerCase());
                sum += item.getEstimatedScore();
           evidenceLinks.add(item.getSkillName() + " (" + item.getProficiencyLevel() + " • " + item.getEstimatedScore() + "/100)");

            }
            if (!items.isEmpty()) avgVerifiedSkillScore = sum / items.size();
        }

        // Fetch live GitHub repositories for project relevance & URLs
        List<Map<String, Object>> repos = fetchUserRepos(username);
        List<String> repoEvidenceUrls = new ArrayList<>();
        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            String rName = (String) r.get("name");
            String rLang = r.get("language") != null ? r.get("language").toString() : "";
            String htmlUrl = (String) r.get("html_url");
            if (!rLang.isEmpty()) candidateSkillsLower.add(rLang.toLowerCase());
            if (repoEvidenceUrls.size() != 4 && htmlUrl != null) {
                repoEvidenceUrls.add(rName + " (" + rLang + ") -> " + htmlUrl);
            }
        }

        // Skill-wise matching against required skills
        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        List<String> requiredList = new ArrayList<>();

        if (requiredSkillsCsv != null && !requiredSkillsCsv.isBlank()) {
            for (String req : requiredSkillsCsv.split(",")) {
                String clean = req.trim();
                if (clean.isEmpty()) continue;
                requiredList.add(clean);
                String lowerReq = clean.toLowerCase();
                boolean found = candidateSkillsLower.stream().anyMatch(cs -> cs.contains(lowerReq) || lowerReq.contains(cs));
                if (found) {
                    matchedSkills.add(clean);
                } else {
                    missingSkills.add(clean);
                }
            }
        }

        int technicalSkillsScore = requiredList.isEmpty()
                ? avgVerifiedSkillScore
                : (int) Math.round(((double) matchedSkills.size() / requiredList.size()) * 100);

        int projectRelevanceScore = Math.min(100, 45 + (repos.size() * 6));
        int engineeringEvidenceScore = Math.min(100, (avgVerifiedSkillScore + projectRelevanceScore) / 2);

        Optional<GitHubHealthReport> healthOpt = healthRepository.findByGithubUsernameIgnoreCase(username);
        int documentationScore = healthOpt.map(GitHubHealthReport::getRepositoryDocumentationScore).orElse(70);

        int weightedOverall = (int) Math.round(
                (technicalSkillsScore * wSkill) +
                (projectRelevanceScore * wProj) +
                (engineeringEvidenceScore * wEvid) +
                (documentationScore * wDoc)
        );

        String explanation = generateMatchExplanation(username, jobRole, weightedOverall, matchedSkills, missingSkills, repoEvidenceUrls);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("githubUsername", username);
        result.put("jobRole", jobRole);
        result.put("overallMatchScore", weightedOverall);
        result.put("technicalSkillsScore", technicalSkillsScore);
        result.put("projectRelevanceScore", projectRelevanceScore);
        result.put("engineeringEvidenceScore", engineeringEvidenceScore);
        result.put("documentationScore", documentationScore);
        result.put("appliedWeights", Map.of(
                "skillsPct", Math.round(wSkill * 100),
                "projectsPct", Math.round(wProj * 100),
                "evidencePct", Math.round(wEvid * 100),
                "documentationPct", Math.round(wDoc * 100)
        ));
        result.put("matchedSkills", matchedSkills);
        result.put("missingSkills", missingSkills);
        result.put("evidenceLinks", repoEvidenceUrls.isEmpty() ? evidenceLinks : repoEvidenceUrls);
        result.put("matchExplanation", explanation);
        result.put("governanceNotice", "Decision-Support Governance: This configurable score summarizes verified technical evidence to assist recruiters. It must never be used as an automated hiring or rejection decision.");

        return result;
    }
    // FEATURE 26: Side-by-Side Job-Related Candidate Comparison
    public Map<String, Object> compareCandidatesSideBySide(List<String> usernames, String focusSkillsCsv) {
        logger.info("Running Bias-Free Side-by-Side Comparison for candidates: {}", usernames);

        List<String> focusSkills = new ArrayList<>();
        if (focusSkillsCsv != null && !focusSkillsCsv.isBlank()) {
            for (String s : focusSkillsCsv.split(",")) {
                if (!s.trim().isEmpty()) focusSkills.add(s.trim());
            }
        }
        if (focusSkills.isEmpty()) {
            focusSkills = List.of("JavaScript", "React", "Backend", "Database");
        }

        List<Map<String, Object>> candidateColumns = new ArrayList<>();

        for (String rawUser : usernames) {
            String u = rawUser.trim();
            if (u.isEmpty()) continue;

            Map<String, Object> col = new LinkedHashMap<>();
            col.put("githubUsername", u);

            Optional<CandidateDiscoveryProfile> discOpt = discoveryRepository.findByGithubUsernameIgnoreCase(u);
            col.put("fullName", discOpt.map(CandidateDiscoveryProfile::getFullName).orElse(u));
            col.put("role", discOpt.map(CandidateDiscoveryProfile::getDeveloperRole).orElse("Software Developer"));

            // Gather skill scores map
            Map<String, Integer> skillScoreLookup = new HashMap<>();
            Optional<SkillAssessment> skillOpt = skillRepository.findByGithubUsernameIgnoreCase(u);
            if (skillOpt.isPresent()) {
                for (SkillItem item : skillOpt.get().getSkills()) {
                    skillScoreLookup.put(item.getSkillName().toLowerCase(), item.getEstimatedScore());
                }
            }

            List<Map<String, Object>> repos = fetchUserRepos(u);
            Set<String> repoLangsLower = new HashSet<>();
            for (Map<String, Object> r : repos) {
                if (r.get("language") != null) {
                    repoLangsLower.add(r.get("language").toString().toLowerCase());
                }
            }

            Map<String, Integer> focusSkillScores = new LinkedHashMap<>();
            for (String fSkill : focusSkills) {
                String lower = fSkill.toLowerCase();
                Integer exact = skillScoreLookup.get(lower);
                if (exact != null) {
                    focusSkillScores.put(fSkill, exact);
                } else {
                    boolean partial = skillScoreLookup.keySet().stream().anyMatch(k -> k.contains(lower) || lower.contains(k))
                            || repoLangsLower.stream().anyMatch(l -> l.contains(lower) || lower.contains(l));
                    focusSkillScores.put(fSkill, partial ? 75 : 0);
                }
            }

            Optional<GitHubHealthReport> healthOpt = healthRepository.findByGithubUsernameIgnoreCase(u);
            int docScore = healthOpt.map(GitHubHealthReport::getRepositoryDocumentationScore).orElse(65);
            int healthScore = healthOpt.map(GitHubHealthReport::getOverallHealthScore).orElse(68);

            Optional<DeveloperResume> resumeOpt = resumeRepository.findByGithubUsernameIgnoreCase(u);
            String resumeSummary = resumeOpt.map(DeveloperResume::getProfessionalSummary)
                    .orElse("Verified GitHub portfolio with " + repos.size() + " public repositories.");

            col.put("skillScores", focusSkillScores);
            col.put("publicProjectsCount", repos.size());
            col.put("documentationScore", docScore);
            col.put("overallHealthScore", healthScore);
            col.put("hasVerifiedResume", resumeOpt.isPresent());
            col.put("resumeSummarySnippet", resumeSummary);
            col.put("githubProfileUrl", "https://github.com" + u);

            candidateColumns.add(col);
        }

        Map<String, Object> comparison = new LinkedHashMap<>();
        comparison.put("evaluatedSkillRows", focusSkills);
        comparison.put("candidates", candidateColumns);
        comparison.put("fairnessGuarantee", "Fairness & Anti-Bias Standard: Comparison evaluates strictly job-related technical skills, project evidence, documentation quality, and resume credentials—excluding all protected personal attributes.");
        return comparison;
    }

    private String generateMatchExplanation(String username, String role, int score, List<String> matched, List<String> missing, List<String> evidence) {
        String prompt = "Write a concise 2-sentence explainable hiring summary for candidate '@" + username + "' applying for '" + role + "' (Weighted Score: " + score + "%).\n" +
                "Matched Skills: " + matched + "\n" +
                "Missing Skills: " + missing + "\n" +
                "Verified Repositories: " + evidence + "\n" +
                "Keep it strictly objective, evidence-based, and non-deterministic.";

        String reply = callGeminiEngine(prompt).replace("*", "").trim();
        if (reply.isEmpty()) {
            return "Candidate @" + username + " achieved a " + score + "% weighted alignment for " + role +
                   " based on verified matches in " + (matched.isEmpty() ? "core repositories" : String.join(", ", matched)) +
                   (missing.isEmpty() ? "." : ", while requiring ramp-up in " + String.join(", ", missing) + ".");
        }
        return reply;
    }

    private List<Map<String, Object>> fetchUserRepos(String username) {
        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=12";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            return res.getBody() != null ? res.getBody() : Collections.emptyList();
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
            logger.error("Gemini API error in RecruiterEvaluationService: {}", e.getMessage());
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
