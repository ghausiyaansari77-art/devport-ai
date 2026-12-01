package com.devport.devport_backend.service;

import com.devport.devport_backend.model.ExecutiveBioProfile;
import com.devport.devport_backend.repository.ExecutiveBioRepository;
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
public class ExecutiveBioService {

    private static final Logger logger = LoggerFactory.getLogger(ExecutiveBioService.class);

    @Autowired
    private ExecutiveBioRepository bioRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public ExecutiveBioProfile getSavedBio(String username) {
        return bioRepository.findByGithubUsernameIgnoreCase(username).orElse(null);
    }

    public ExecutiveBioProfile generateExecutiveBios(String username, String targetRole, String tone) {
        logger.info("Generating evidence-grounded Executive Bios for {} (Role: {}, Tone: {})", username, targetRole, tone);

        ExecutiveBioProfile profile = bioRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new ExecutiveBioProfile());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        // Gather actual GitHub evidence
        String userUrl = githubApiUrl + "/users/" + username;
        ResponseEntity<Map> userRes = restTemplate.exchange(userUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> userData = userRes.getBody() != null ? userRes.getBody() : Collections.emptyMap();
        String fullName = userData.get("name") != null ? userData.get("name").toString() : username;

        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=12";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        Set<String> verifiedLanguages = new LinkedHashSet<>();
        List<String> verifiedProjects = new ArrayList<>();

        for (Map<String, Object> r : repos) {
            if (Boolean.TRUE.equals(r.get("fork"))) continue;
            String name = (String) r.get("name");
            String lang = (String) r.get("language");
            String desc = (String) r.get("description");
            if (lang != null) verifiedLanguages.add(lang);
            verifiedProjects.add(name + (desc != null ? " (" + desc + ")" : ""));
        }

        String prompt = "You are an Executive Tech Career Strategist writing bios for developer '" + fullName + "' (@" + username + ").\n" +
                "Target Role: " + targetRole + "\n" +
                "Desired Tone: " + tone + "\n" +
                "Verified Languages from GitHub: " + verifiedLanguages + "\n" +
                "Verified Repositories: " + verifiedProjects + "\n\n" +
                "CRITICAL GROUNDING RULE: Base all claims STRICTLY on the verified languages and repositories above. Do NOT invent years of experience, companies, or unverified technologies.\n\n" +
                "=== STRICT OUTPUT FORMAT ===\n" +
                "Return exactly 4 sections separated by '|||' (no markdown headers or labels):\n" +
                "Section 1: Short Bio (2-3 crisp lines professional introduction).\n" +
                "Section 2: Professional Bio (Detailed 1-paragraph developer introduction highlighting verified projects and stack).\n" +
                "Section 3: Recruiter-Focused Bio (High-impact summary tailored for technical recruiters hiring for " + targetRole + ").\n" +
                "Section 4: LinkedIn About Summary (Engaging 2-paragraph LinkedIn About section with verified technical strengths).";

        String aiResponse = callGeminiEngine(prompt);
        String[] sections = aiResponse.split("\\|\\|\\|");

        profile.setGithubUsername(username);
        profile.setTargetRole(targetRole);
        profile.setSelectedTone(tone);
        profile.setShortBio(extractSection(sections, 0, fullName + " is a " + targetRole + " building practical projects with " + String.join(", ", verifiedLanguages) + "."));
        profile.setProfessionalBio(extractSection(sections, 1, "Software developer with hands-on repository experience across " + String.join(", ", verifiedLanguages) + "."));
        profile.setRecruiterBio(extractSection(sections, 2, "Results-oriented " + targetRole + " demonstrating real-world implementation in public GitHub repositories."));
        profile.setLinkedinSummary(extractSection(sections, 3, "Passionate " + targetRole + " focused on building clean, reliable software solutions backed by public open-source repositories."));
        profile.setEvidenceGroundingNote("Evidence Grounding: Generated strictly from " + verifiedProjects.size() + " public GitHub repositories and verified languages (" + String.join(", ", verifiedLanguages) + ").");
        profile.setUpdatedAt(LocalDateTime.now().toString());

        return bioRepository.save(profile);
    }

    public ExecutiveBioProfile saveEditedBios(String username, ExecutiveBioProfile updatedPayload) {
        ExecutiveBioProfile profile = bioRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new ExecutiveBioProfile());

        profile.setGithubUsername(username);
        if (updatedPayload.getTargetRole() != null) profile.setTargetRole(updatedPayload.getTargetRole());
        if (updatedPayload.getSelectedTone() != null) profile.setSelectedTone(updatedPayload.getSelectedTone());
        profile.setShortBio(updatedPayload.getShortBio());
        profile.setProfessionalBio(updatedPayload.getProfessionalBio());
        profile.setRecruiterBio(updatedPayload.getRecruiterBio());
        profile.setLinkedinSummary(updatedPayload.getLinkedinSummary());
        profile.setUpdatedAt(LocalDateTime.now().toString());

        return bioRepository.save(profile);
    }

    private String extractSection(String[] sections, int index, String fallback) {
        if (sections.length > index && !sections[index].trim().isEmpty()) {
            return sections[index].replace("*", "").trim();
        }
        return fallback;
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
            logger.error("Gemini API error in ExecutiveBioService: {}", e.getMessage());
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
