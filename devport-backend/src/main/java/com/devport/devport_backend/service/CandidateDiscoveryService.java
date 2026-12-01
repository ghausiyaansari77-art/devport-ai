package com.devport.devport_backend.service;

import com.devport.devport_backend.model.*;
import com.devport.devport_backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class CandidateDiscoveryService {

    @Autowired
    private CandidateDiscoveryRepository discoveryRepository;

    @Autowired
    private DeveloperProfileRepository profileRepository;

    @Autowired
    private SkillAssessmentRepository skillRepository;

    @Autowired
    private DeveloperResumeRepository resumeRepository;

    @Autowired
    private RepositoryQualityRepository qualityRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    // Developer Explicit Opt-In / Privacy Consent Control
    public CandidateDiscoveryProfile updateCandidateConsent(String username, boolean openToRecruiters,
                                                            boolean shareLocation, String developerRole,
                                                            String experienceLevel, String customSkillsCsv) {
        CandidateDiscoveryProfile entry = discoveryRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new CandidateDiscoveryProfile());

        Optional<DeveloperProfile> devOpt = profileRepository.findByGithubUsernameIgnoreCase(username);
        String fullName = devOpt.map(DeveloperProfile::getFullName).orElse(username);
        String location = devOpt.map(DeveloperProfile::getLocation).orElse("");
        String blog = "https://github.com" + username;


        int repoCount = devOpt.map(DeveloperProfile::getPublicReposCount).orElse(0);
        String bio = devOpt.map(DeveloperProfile::getBio).orElse("Software developer verified via GitHub portfolio.");

        // Extract verified languages and skills from SkillAssessment if available
        Set<String> langs = new LinkedHashSet<>();
        Set<String> skills = new LinkedHashSet<>();
        Optional<SkillAssessment> skillOpt = skillRepository.findByGithubUsernameIgnoreCase(username);
        if (skillOpt.isPresent()) {
            for (SkillItem item : skillOpt.get().getSkills()) {
                skills.add(item.getSkillName());
                if ("Language".equalsIgnoreCase(item.getCategory())) {
                    langs.add(item.getSkillName());
                }
            }
        }
        if (customSkillsCsv != null && !customSkillsCsv.isBlank()) {
            for (String s : customSkillsCsv.split(",")) {
                if (!s.trim().isEmpty()) skills.add(s.trim());
            }
        }
        if (langs.isEmpty() && !skills.isEmpty()) {
            langs.addAll(skills);
        }

        entry.setGithubUsername(username.trim());
        entry.setOpenToRecruiters(openToRecruiters);
        entry.setShareLocationConsent(shareLocation);
        entry.setFullName(fullName);
        entry.setDeveloperRole(developerRole != null && !developerRole.isBlank() ? developerRole.trim() : "Full Stack Developer");
        entry.setExperienceLevel(experienceLevel != null && !experienceLevel.isBlank() ? experienceLevel.trim() : "1-3 Years");
        entry.setPrimaryLanguagesCsv(String.join(", ", langs));
        entry.setTechnicalSkillsCsv(String.join(", ", skills));
        entry.setVoluntaryLocation(shareLocation && location != null ? location : "Hidden by Candidate Privacy");
        entry.setPublicRepoCount(repoCount);
        entry.setPortfolioUrl(blog != null ? blog : "");
        entry.setHasPortfolio(blog != null && !blog.isBlank());
        entry.setProfileSummary(bio);
        entry.setOptedInAt(LocalDateTime.now().toString());

        return discoveryRepository.save(entry);
    }

    public CandidateDiscoveryProfile getConsentStatus(String username) {
        return discoveryRepository.findByGithubUsernameIgnoreCase(username).orElse(null);
    }

    // FEATURE 23: Multi-Filter Consented Candidate Search Engine
    public List<CandidateDiscoveryProfile> searchConsentedCandidates(
            String language, String skill, String role, String experience,
            String location, Integer minRepos, Boolean portfolioOnly) {

        List<CandidateDiscoveryProfile> pool = discoveryRepository.findByOpenToRecruitersTrueOrderByIdDesc();
        List<CandidateDiscoveryProfile> filtered = new ArrayList<>();

        for (CandidateDiscoveryProfile c : pool) {
            if (language != null && !language.isBlank()) {
                String langs = (c.getPrimaryLanguagesCsv() + " " + c.getTechnicalSkillsCsv()).toLowerCase();
                if (!langs.contains(language.trim().toLowerCase())) continue;
            }
            if (skill != null && !skill.isBlank()) {
                String allSkills = (c.getTechnicalSkillsCsv() + " " + c.getPrimaryLanguagesCsv()).toLowerCase();
                boolean allMatch = true;
                for (String token : skill.split(",")) {
                    if (!token.trim().isEmpty() && !allSkills.contains(token.trim().toLowerCase())) {
                        allMatch = false;
                        break;
                    }
                }
                if (!allMatch) continue;
            }
            if (role != null && !role.isBlank() && !role.equalsIgnoreCase("ALL")) {
                if (c.getDeveloperRole() == null || !c.getDeveloperRole().toLowerCase().contains(role.trim().toLowerCase())) continue;
            }
            if (experience != null && !experience.isBlank() && !experience.equalsIgnoreCase("ALL")) {
                if (c.getExperienceLevel() == null || !c.getExperienceLevel().toLowerCase().contains(experience.trim().toLowerCase())) continue;
            }
            if (location != null && !location.isBlank()) {
                if (!c.isShareLocationConsent() || c.getVoluntaryLocation() == null
                        || !c.getVoluntaryLocation().toLowerCase().contains(location.trim().toLowerCase())) {
                    continue;
                }
            }
            if (minRepos != null && minRepos > 0) {
                if (minRepos > c.getPublicRepoCount()) continue;
            }
            if (Boolean.TRUE.equals(portfolioOnly)) {
                if (!c.isHasPortfolio()) continue;
            }
            filtered.add(c);
        }

        return filtered;
    }

    // FEATURE 24: Complete 360-Degree Candidate Profile Viewer
    public Map<String, Object> getCompleteCandidateDossier(String username) {
        CandidateDiscoveryProfile consent = discoveryRepository.findByGithubUsernameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Candidate has not opted into public recruiter discovery."));

        if (!consent.isOpenToRecruiters()) {
            throw new RuntimeException("Access Restricted: Candidate has disabled recruiter visibility.");
        }

        Map<String, Object> dossier = new LinkedHashMap<>();
        dossier.put("candidate", consent);

        // Fetch live GitHub repositories with direct source URLs & quality scores
        List<Map<String, Object>> repoCards = new ArrayList<>();
        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=8";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            List<Map<String, Object>> rawRepos = res.getBody() != null ? res.getBody() : Collections.emptyList();

            for (Map<String, Object> r : rawRepos) {
                if (Boolean.TRUE.equals(r.get("fork"))) continue;
                String rName = (String) r.get("name");
                Map<String, Object> card = new LinkedHashMap<>();
                card.put("name", rName);
                card.put("description", r.getOrDefault("description", "Software repository"));
                card.put("language", r.getOrDefault("language", "Code"));
                card.put("stars", r.getOrDefault("stargazers_count", 0));
                card.put("htmlUrl", r.get("html_url"));

                Optional<RepositoryQualityReport> qOpt = qualityRepository
                        .findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(username, rName);
                card.put("qualityScore", qOpt.map(RepositoryQualityReport::getOverallQualityScore).orElse(null));
                card.put("securityRating", qOpt.map(RepositoryQualityReport::getSecurityRating).orElse(null));
                repoCards.add(card);
            }
        } catch (Exception ignored) {
        }
        dossier.put("repositories", repoCards);

        // Attach Verified Resume if created by candidate
        Optional<DeveloperResume> resumeOpt = resumeRepository.findByGithubUsernameIgnoreCase(username);
        dossier.put("resume", resumeOpt.orElse(null));

        // Attach Skill Assessment Summary
        Optional<SkillAssessment> skillOpt = skillRepository.findByGithubUsernameIgnoreCase(username);
        dossier.put("skillAssessment", skillOpt.orElse(null));

        return dossier;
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
