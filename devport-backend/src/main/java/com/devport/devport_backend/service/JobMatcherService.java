package com.devport.devport_backend.service;

import com.devport.devport_backend.model.JobMatchRecord;
import com.devport.devport_backend.repository.JobMatchRepository;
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
public class JobMatcherService {

    private static final Logger logger = LoggerFactory.getLogger(JobMatcherService.class);

    @Autowired
    private JobMatchRepository jobMatchRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public List<JobMatchRecord> getSavedJobHistory(String username) {
        return jobMatchRepository.findByGithubUsernameIgnoreCaseOrderByIdDesc(username);
    }

    public void deleteJobRecord(Long id) {
        jobMatchRepository.deleteById(id);
    }

    public JobMatchRecord evaluateAndSaveJobMatch(String username, String jobTitle, String companyName, String jobDescription) {
        logger.info("Evaluating Holistic Job Match for {} -> {} at {}", username, jobTitle, companyName);

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=15";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        Set<String> candidateLanguages = new LinkedHashSet<>();
        List<String> projectSummaries = new ArrayList<>();

        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            String name = (String) r.get("name");
            String lang = (String) r.get("language");
            String desc = (String) r.get("description");
            if (lang != null) candidateLanguages.add(lang);
            projectSummaries.add(name + " (" + (lang != null ? lang : "Code") + "): " + (desc != null ? desc : "Software project"));
        }

        String prompt = "You are a Principal Technical Recruiter & Hiring Bar-Raiser.\n" +
                "Compare the Candidate's GitHub Profile against the Target Job Role.\n" +
                "Candidate Verified Languages: " + candidateLanguages + "\n" +
                "Candidate Verified Projects:\n" + String.join("\n", projectSummaries) + "\n\n" +
                "Target Job Title: " + jobTitle + " | Company: " + companyName + "\n" +
                "Job Description:\n" + jobDescription + "\n\n" +
                "CRITICAL INTEGRITY RULE: Never fabricate skills. Only list skills in Matching if verified in the candidate's languages or projects.\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 6 sections separated by '|||' (no markdown headers or bullets):\n" +
                "Section 1: Overall Match Score (integer 0 to 100)\n" +
                "Section 2: 2-sentence Skill Gap Analysis explaining where the candidate fits and what gaps exist.\n" +
                "Section 3: Comma-separated list of Matching Skills.\n" +
                "Section 4: Comma-separated list of Missing Skills.\n" +
                "Section 5: 3 Recommended Bridge Projects separated by ';;' to close the missing skill gaps.\n" +
                "Section 6: 3 Resume Optimization Suggestions separated by ';;' tailored to this role.";

        String aiText = callGeminiEngine(prompt);
        List<String> sections = Arrays.asList(aiText.split("\\|\\|\\|"));

        int score = 60;
        try {
            if (!sections.isEmpty()) {
                String digits = sections.get(0).replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    score = Math.min(100, Math.max(10, Integer.parseInt(digits)));
                }
            }
        } catch (NumberFormatException ignored) {
        }

        String gapSummary = (sections.size() > 1 && !sections.get(1).trim().isEmpty())
                ? sections.get(1).replace("*", "").trim()
                : "Candidate demonstrates foundational engineering skills; bridging missing stack requirements will strengthen fit.";

        List<String> matching = splitCsv(sections, 2, new ArrayList<>(candidateLanguages));
        List<String> missing = splitCsv(sections, 3, List.of("Automated Testing", "Production Deployment"));
        List<String> recProjects = splitItems(sections, 4, List.of("Build an end-to-end capstone project using the missing tech stack", "Add automated unit & integration tests"));
        List<String> resumeTips = splitItems(sections, 5, List.of("Highlight verified GitHub architecture in your top 2 project bullets", "Include relevant technical keywords from the job description"));

        JobMatchRecord record = new JobMatchRecord();
        record.setGithubUsername(username);
        record.setJobTitle(jobTitle != null && !jobTitle.isBlank() ? jobTitle.trim() : "Target Engineering Role");
        record.setCompanyName(companyName != null && !companyName.isBlank() ? companyName.trim() : "Target Company");
        record.setJobDescriptionSnippet(jobDescription.length() > 300 ? jobDescription.substring(0, 300) + "..." : jobDescription);
        record.setOverallMatchScore(score);
        record.setSkillGapSummary(gapSummary);
        record.setMatchingSkills(matching);
        record.setMissingSkills(missing);
        record.setRecommendedProjects(recProjects);
        record.setResumeOptimizationTips(resumeTips);
        record.setEvaluatedAt(LocalDateTime.now().toString());

        return jobMatchRepository.save(record);
    }

    private List<String> splitCsv(List<String> sections, int idx, List<String> fallback) {
        List<String> list = new ArrayList<>();
        if (sections.size() > idx && !sections.get(idx).trim().isEmpty()) {
            for (String s : sections.get(idx).split(",")) {
                String clean = s.replace("*", "").replace("-", "").trim();
                if (!clean.isEmpty() && !clean.equalsIgnoreCase("None")) list.add(clean);
            }
        }
        return list.isEmpty() ? fallback : list;
    }

    private List<String> splitItems(List<String> sections, int idx, List<String> fallback) {
        List<String> list = new ArrayList<>();
        if (sections.size() > idx && !sections.get(idx).trim().isEmpty()) {
            for (String s : sections.get(idx).split(";;")) {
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
            logger.error("Gemini API error in JobMatcherService: {}", e.getMessage());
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
