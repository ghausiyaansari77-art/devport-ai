package com.devport.devport_backend.service;

import com.devport.devport_backend.model.DeveloperProfile;
import com.devport.devport_backend.repository.DeveloperProfileRepository;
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
import java.time.Period;
import java.time.ZonedDateTime;
import java.util.*;

@Service
public class ProfileAnalyzerService {

    private static final Logger logger = LoggerFactory.getLogger(ProfileAnalyzerService.class);

    @Autowired
    private DeveloperProfileRepository profileRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

   
    @Cacheable(value = "githubProfiles", key = "#username.toLowerCase()", unless = "#result == null")
    public DeveloperProfile analyzeProfile(String username) {
        logger.info("Fetching live GitHub profile from API for user: {}", username);
        return fetchAndComputeProfile(username);
    }

   
    @CacheEvict(value = "githubProfiles", key = "#username.toLowerCase()")
    public DeveloperProfile refreshProfile(String username) {
        logger.info("Cache evicted. Refreshing live GitHub profile for user: {}", username);
        return fetchAndComputeProfile(username);
    }

    private DeveloperProfile fetchAndComputeProfile(String username) {
        DeveloperProfile profile = profileRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new DeveloperProfile());

        HttpHeaders headers = new HttpHeaders();
        headers.set("User-Agent", "DevPort-AI-Architect");
        HttpEntity<String> entity = new HttpEntity<>(headers);

      
        String userUrl = githubApiUrl + "/users/" + username;
        ResponseEntity<Map> response = restTemplate.exchange(userUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> data = response.getBody();

        if (data == null) {
            throw new RuntimeException("GitHub user not found: " + username);
        }

        profile.setGithubUsername((String) data.get("login"));
        profile.setFullName(data.get("name") != null ? (String) data.get("name") : (String) data.get("login"));
        profile.setAvatarUrl((String) data.get("avatar_url"));
        profile.setBio((String) data.get("bio"));
        profile.setLocation((String) data.get("location"));
        profile.setFollowersCount((Integer) data.getOrDefault("followers", 0));
        profile.setFollowingCount((Integer) data.getOrDefault("following", 0));
        profile.setPublicReposCount((Integer) data.getOrDefault("public_repos", 0));
        profile.setProfileUrl((String) data.get("html_url"));

        String createdAtStr = (String) data.get("created_at");
        if (createdAtStr != null) {
            ZonedDateTime createdDate = ZonedDateTime.parse(createdAtStr);
            Period age = Period.between(createdDate.toLocalDate(), ZonedDateTime.now().toLocalDate());
            profile.setAccountAge(age.getYears() + " Years, " + age.getMonths() + " Months");
        } else {
            profile.setAccountAge("Unknown");
        }

       
        boolean hasReadme = checkProfileReadme(username, entity);
        profile.setHasProfileReadme(hasReadme);

        // 4. Profile Completeness Check, Health Score (0-100) & Suggestions
        computeHealthAndSuggestions(profile);
        profile.setLastAnalyzedAt(LocalDateTime.now().toString());


        return profileRepository.save(profile);
    }

    private boolean checkProfileReadme(String username, HttpEntity<String> entity) {
        try {
            String readmeRepoUrl = githubApiUrl + "/repos/" + username + "/" + username;
            ResponseEntity<Map> res = restTemplate.exchange(readmeRepoUrl, HttpMethod.GET, entity, Map.class);
            return res.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

        private void computeHealthAndSuggestions(DeveloperProfile profile) {
        int score = 20;
        List<String> missing = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        if (profile.getFullName() != null && !profile.getFullName().equalsIgnoreCase(profile.getGithubUsername())) {
            score += 10;
        } else {
            missing.add("Full Name");
            suggestions.add("Add your full name to your GitHub profile to build recruiter trust.");
        }

        if (profile.getBio() != null && profile.getBio().trim().length() >= 15) {
            score += 20;
        } else {
            missing.add("Detailed Bio");
            suggestions.add("Enhance your GitHub bio by highlighting your primary tech stack and engineering focus.");
        }

        if (profile.getLocation() != null && !profile.getLocation().trim().isEmpty()) {
            score += 10;
        } else {
            missing.add("Location");
            suggestions.add("Specify your current city or region to help recruiters filter by hiring location.");
        }

        if (profile.isHasProfileReadme()) {
            score += 20;
        } else {
            missing.add("Profile README (" + profile.getGithubUsername() + "/" + profile.getGithubUsername() + ")");
            suggestions.add("Create a special Profile README repository to showcase your top projects and tech stack.");
        }

        if (profile.getPublicReposCount() >= 5) {
            score += 15;
        } else {
            missing.add("Minimum 5 Public Repositories");
            suggestions.add("Pin your best repositories and maintain at least 5 quality public projects.");
        }

        if (profile.getFollowersCount() >= 5) {
            score += 5;
        } else {
            suggestions.add("Engage with the open-source community and add clear descriptions to all repositories.");
        }

        profile.setProfileHealthScore(Math.min(100, score));
        profile.setMissingInformation(missing);
        profile.setImprovementSuggestions(suggestions);
    }

}
