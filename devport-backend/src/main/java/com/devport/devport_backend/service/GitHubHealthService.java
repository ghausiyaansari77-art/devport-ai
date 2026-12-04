package com.devport.devport_backend.service;

import com.devport.devport_backend.model.GitHubHealthReport;
import com.devport.devport_backend.repository.GitHubHealthRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.*;

@Service
public class GitHubHealthService {

    private static final Logger logger = LoggerFactory.getLogger(GitHubHealthService.class);

    @Autowired
    private GitHubHealthRepository healthRepository;

    @Value("${github.api.url:https://api.github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "githubHealthReports", key = "#username.toLowerCase()", unless = "#result == null")
    public GitHubHealthReport evaluateGitHubHealth(String username) {
        logger.info("Computing 4-Pillar GitHub Health Score for: {}", username);
        return computeHealthScore(username);
    }

    @CacheEvict(value = "githubHealthReports", key = "#username.toLowerCase()")
    public GitHubHealthReport refreshGitHubHealth(String username) {
        logger.info("Evicting cache and recomputing 4-Pillar GitHub Health Score for: {}", username);
        return computeHealthScore(username);
    }

    private GitHubHealthReport computeHealthScore(String username) {
        GitHubHealthReport report = healthRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new GitHubHealthReport());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        String userUrl = githubApiUrl + "/users/" + username;
        ResponseEntity<Map> userRes = restTemplate.exchange(userUrl, HttpMethod.GET, entity, Map.class);
        Map<String, Object> user = userRes.getBody();
        if (user == null) {
            throw new RuntimeException("GitHub user not found: " + username);
        }

        boolean hasProfileReadme = checkProfileReadmeExists(username, entity);

        int completeness = 20;
        if (user.get("name") != null && !user.get("name").toString().isBlank()) completeness += 15;
        if (user.get("bio") != null && !user.get("bio").toString().isBlank()) completeness += 20;
        if (user.get("location") != null && !user.get("location").toString().isBlank()) completeness += 10;
        if (user.get("blog") != null && !user.get("blog").toString().isBlank()) completeness += 10;
        if (hasProfileReadme) completeness += 25;
        completeness = Math.min(100, completeness);

        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=pushed&per_page=20";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        int nonForkCount = 0;
        int reposWithDesc = 0;
        int reposWithTopicsOrLicense = 0;
        int activeRepos90d = 0;
        int reposWithReadme = 0;
        ZonedDateTime now = ZonedDateTime.now();

        for (Map<String, Object> repo : repos) {
            if (Boolean.TRUE.equals(repo.get("fork"))) continue;
            nonForkCount++;

            String repoName = (String) repo.get("name");
            if (repo.get("description") != null && !repo.get("description").toString().isBlank()) {
                reposWithDesc++;
            }
            List<?> topics = (List<?>) repo.get("topics");
            if ((topics != null && !topics.isEmpty()) || repo.get("license") != null) {
                reposWithTopicsOrLicense++;
            }

                       String pushedAt = (String) repo.get("pushed_at");
            if (pushedAt != null) {
                long days = Duration.between(ZonedDateTime.parse(pushedAt), now).toDays();
                if (Math.max(days, 90) == 90) {
                    activeRepos90d++;
                }
            }

            if (Math.max(nonForkCount, 6) == 6 && checkRepoFileExists(username, repoName, "README.md", entity)) {
                reposWithReadme++;
            }
        }

        int sampledCount = Math.min(nonForkCount, 6);
        int docScore = sampledCount != 0
                ? (int) Math.round(((double) reposWithReadme / sampledCount) * 70 + ((double) reposWithDesc / nonForkCount) * 30)
                : 20;
        if (hasProfileReadme) docScore = Math.min(100, docScore + 10);



        int orgScore = nonForkCount > 0
                ? Math.min(100, 40 + (int) Math.round(((double) reposWithDesc / nonForkCount) * 35) + (int) Math.round(((double) reposWithTopicsOrLicense / nonForkCount) * 25))
                : 30;

        int activityScore = nonForkCount > 0
                ? Math.min(100, 25 + (activeRepos90d * 18))
                : 20;

        int overall = (int) Math.round((completeness * 0.25) + (docScore * 0.25) + (orgScore * 0.25) + (activityScore * 0.25));

        String tier = overall >= 80 ? "Recruiter-Ready Elite" : overall >= 60 ? "Strong Engineering Presence" : "Needs Profile Optimization";

        List<String> notes = List.of(
                "Profile Completeness (" + completeness + "/100): Evaluates bio, profile README, location, and portfolio links.",
                "Repository Documentation (" + docScore + "/100): Measures README presence and clear project descriptions across sampled repos.",
                "Project Organization (" + orgScore + "/100): Reflects repository metadata hygiene, topics, licensing, and structured descriptions.",
                "Development Activity (" + activityScore + "/100): Tracks active repositories updated within the last 90 days."
        );

        report.setGithubUsername(username);
        report.setOverallHealthScore(overall);
        report.setProfileCompletenessScore(completeness);
        report.setRepositoryDocumentationScore(docScore);
        report.setProjectOrganizationScore(orgScore);
        report.setDevelopmentActivityScore(activityScore);
        report.setHealthTier(tier);
        report.setPillarBreakdownNotes(notes);
        report.setSeparationDisclaimer("Distinction Note: GitHub Health Score evaluates profile presentation, documentation hygiene, and repository organization—it is kept strictly separate from technical coding skill scores.");
        report.setEvaluatedAt(LocalDateTime.now().toString());

        return healthRepository.save(report);
    }

    private boolean checkProfileReadmeExists(String username, HttpEntity<String> entity) {
        return checkRepoFileExists(username, username, "README.md", entity);
    }

    private boolean checkRepoFileExists(String username, String repoName, String path, HttpEntity<String> entity) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/contents/" + path;
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return res.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

   private HttpHeaders createGitHubHeaders() {
    HttpHeaders headers = new HttpHeaders();

    headers.set("User-Agent", "DevPort-AI-Architect");
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
    headers.set("X-GitHub-Api-Version", "2022-11-28");

    boolean tokenConfigured =
            githubApiToken != null && !githubApiToken.trim().isEmpty();

    logger.info("GitHub token configured: {}", tokenConfigured);

    if (tokenConfigured) {
        headers.setBearerAuth(githubApiToken.trim());
    }

    return headers;
}
}
