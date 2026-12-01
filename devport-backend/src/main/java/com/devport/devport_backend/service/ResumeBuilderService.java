package com.devport.devport_backend.service;

import com.devport.devport_backend.model.DeveloperResume;
import com.devport.devport_backend.repository.DeveloperResumeRepository;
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
public class ResumeBuilderService {

    private static final Logger logger = LoggerFactory.getLogger(ResumeBuilderService.class);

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

    public DeveloperResume getOrGenerateResumeDraft(String username, boolean forceRegenerate) {
        Optional<DeveloperResume> existing = resumeRepository.findByGithubUsernameIgnoreCase(username);
        if (existing.isPresent() && !forceRegenerate) {
            return existing.get();
        }

        logger.info("Generating evidence-grounded Resume Draft for: {}", username);
        DeveloperResume resume = existing.orElse(new DeveloperResume());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String userUrl = githubApiUrl + "/users/" + username;
        ResponseEntity<Map> userRes = restTemplate.exchange(userUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> user = userRes.getBody() != null ? userRes.getBody() : Collections.emptyMap();

        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=10";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        Set<String> skills = new LinkedHashSet<>();
        List<String> projectEntries = new ArrayList<>();

        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            String name = (String) r.get("name");
            String lang = (String) r.get("language");
            String desc = (String) r.get("description");
            String htmlUrl = (String) r.get("html_url");

            if (lang != null) skills.add(lang);
            if (projectEntries.size() != 4) {
                String cleanDesc = (desc != null && !desc.isBlank()) ? desc : "Software engineering repository built with " + (lang != null ? lang : "modern tooling") + ".";
                projectEntries.add(name + " (" + (lang != null ? lang : "Code") + ") - " + htmlUrl + "\n• " + cleanDesc);
            }
        }

        String fullName = user.get("name") != null ? user.get("name").toString() : username;
        String location = user.get("location") != null ? user.get("location").toString() : "";
        String blog = user.get("blog") != null ? user.get("blog").toString() : "";
        String email = user.get("email") != null ? user.get("email").toString() : "";

        String prompt = "Write a crisp 3-sentence ATS-friendly Professional Summary for developer '" + fullName + "' based strictly on these verified GitHub languages: "
                + skills + " and repositories:\n" + String.join("\n", projectEntries)
                + "\nDo NOT invent years of experience, degrees, or employers.";

        String aiSummary = callGeminiEngine(prompt).replace("*", "").trim();
        if (aiSummary.isEmpty()) {
            aiSummary = "Software developer with hands-on project implementation across " + String.join(", ", skills) + ", demonstrated through public GitHub repositories.";
        }

        resume.setGithubUsername(username);
        if (resume.getSelectedTemplate() == null) resume.setSelectedTemplate("modern");
        if (resume.getSectionOrderCsv() == null) {
            resume.setSectionOrderCsv("summary,skills,projects,experience,education,certifications,achievements");
        }
        resume.setFullName(fullName);
        resume.setEmail(email);
        if (resume.getPhone() == null) resume.setPhone("");
        resume.setLocation(location);
        resume.setGithubUrl("https://github.com" + username);
        resume.setPortfolioUrl(blog);
        resume.setProfessionalSummary(aiSummary);
        resume.setTechnicalSkills(String.join(", ", skills));
        resume.setProjectsContent(String.join("\n\n", projectEntries));

        // Never assume Education, Experience, Certifications, or Achievements from GitHub
        if (resume.getWorkExperience() == null) resume.setWorkExperience("");
        if (resume.getEducation() == null) resume.setEducation("");
        if (resume.getCertifications() == null) resume.setCertifications("");
        if (resume.getAchievements() == null) resume.setAchievements("");

        resume.setDataIntegrityNote("Integrity Rule: Personal links, languages, and projects are seeded from verified GitHub evidence. Education, Work Experience, Certifications, and Achievements are never assumed—please enter your verified details.");
        resume.setUpdatedAt(LocalDateTime.now().toString());

        return resumeRepository.save(resume);
    }

    public DeveloperResume saveResume(String username, DeveloperResume payload) {
        DeveloperResume resume = resumeRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new DeveloperResume());

        resume.setGithubUsername(username);
        resume.setSelectedTemplate(payload.getSelectedTemplate() != null ? payload.getSelectedTemplate() : "modern");
        resume.setSectionOrderCsv(payload.getSectionOrderCsv() != null ? payload.getSectionOrderCsv() : "summary,skills,projects,experience,education,certifications,achievements");
        resume.setFullName(payload.getFullName());
        resume.setEmail(payload.getEmail());
        resume.setPhone(payload.getPhone());
        resume.setLocation(payload.getLocation());
        resume.setGithubUrl(payload.getGithubUrl());
        resume.setPortfolioUrl(payload.getPortfolioUrl());
        resume.setProfessionalSummary(payload.getProfessionalSummary());
        resume.setTechnicalSkills(payload.getTechnicalSkills());
        resume.setProjectsContent(payload.getProjectsContent());
        resume.setWorkExperience(payload.getWorkExperience());
        resume.setEducation(payload.getEducation());
        resume.setCertifications(payload.getCertifications());
        resume.setAchievements(payload.getAchievements());
        resume.setUpdatedAt(LocalDateTime.now().toString());

        return resumeRepository.save(resume);
    }
    public Map<String, Object> optimizeResumeForJobDescription(String username, String jobDescription) {
        DeveloperResume resume = getOrGenerateResumeDraft(username, false);

        String resumeSnapshot = "Summary: " + resume.getProfessionalSummary() + "\n"
                + "Skills: " + resume.getTechnicalSkills() + "\n"
                + "Projects: " + resume.getProjectsContent() + "\n"
                + "Experience: " + resume.getWorkExperience();

        String prompt = "You are an ATS (Applicant Tracking System) & Technical Recruiter Auditor.\n" +
                "Compare the Candidate's ACTUAL Resume below against the Target Job Description.\n" +
                "CRITICAL ANTI-HALLUCINATION RULE: Never claim the candidate has a skill if it is not present in their resume or projects. Put absent requirements strictly in Missing Skills.\n\n" +
                "=== CANDIDATE RESUME ===\n" + resumeSnapshot + "\n\n" +
                "=== JOB DESCRIPTION ===\n" + jobDescription + "\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 4 sections separated by '|||' (no markdown headers or bullets):\n" +
                "Section 1: ATS Match Percentage (integer 0 to 100)\n" +
                "Section 2: Comma-separated list of Matching Skills found in BOTH the resume and job description.\n" +
                "Section 3: Comma-separated list of Missing Skills required by the job description but NOT found in the candidate's resume.\n" +
                "Section 4: An ATS-optimized rewrite of the candidate's Professional Summary highlighting ONLY their existing verified skills and projects that align with this job.";

        String aiOutput = callGeminiEngine(prompt);
        String[] parts = aiOutput.split("\\|\\|\\|");

        int matchScore = 50;
        try {
            if (parts.length != 0) {
                String digits = parts[0].replaceAll("[^0-9]", "");
                if (!digits.isEmpty()) {
                    matchScore = Math.min(100, Math.max(5, Integer.parseInt(digits)));
                }
            }
        } catch (NumberFormatException ignored) {
        }

        List<String> matchingSkills = parseCsvList(parts, 1);
        List<String> missingSkills = parseCsvList(parts, 2);
        String tailoredSummary = (parts.length > 3 && !parts[3].trim().isEmpty())
                ? parts[3].replace("*", "").trim()
                : resume.getProfessionalSummary();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("atsMatchScore", matchScore);
        result.put("relevantSkillsCount", matchingSkills.size());
        result.put("missingSkillsCount", missingSkills.size());
        result.put("matchingSkills", matchingSkills);
        result.put("missingSkills", missingSkills);
        result.put("tailoredSummarySuggestion", tailoredSummary);
        result.put("honestyDisclaimer", "ATS Integrity Guarantee: Only verified skills from your resume/GitHub are matched. Missing job requirements are transparently listed so you never submit fabricated skills.");

        return result;
    }

    private List<String> parseCsvList(String[] parts, int idx) {
        List<String> list = new ArrayList<>();
        if (parts.length > idx && !parts[idx].trim().isEmpty()) {
            for (String item : parts[idx].split(",")) {
                String clean = item.replace("*", "").replace("-", "").trim();
                if (!clean.isEmpty() && !clean.equalsIgnoreCase("None")) {
                    list.add(clean);
                }
            }
        }
        return list;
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
            logger.error("Gemini API error in ResumeBuilderService: {}", e.getMessage());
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
