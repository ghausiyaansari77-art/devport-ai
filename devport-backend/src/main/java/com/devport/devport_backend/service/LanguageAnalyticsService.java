package com.devport.devport_backend.service;

import com.devport.devport_backend.model.LanguageAnalytics;
import com.devport.devport_backend.model.LanguageStatItem;
import com.devport.devport_backend.model.LanguageTimelinePoint;
import com.devport.devport_backend.repository.LanguageAnalyticsRepository;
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
import java.util.*;

@Service
public class LanguageAnalyticsService {

    private static final Logger logger = LoggerFactory.getLogger(LanguageAnalyticsService.class);

    @Autowired
    private LanguageAnalyticsRepository analyticsRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "languageAnalytics", key = "#username.toLowerCase()", unless = "#result == null")
    public LanguageAnalytics analyzeLanguageDistribution(String username) {
        logger.info("Computing byte-level language distribution & timeline for: {}", username);
        return computeAnalytics(username);
    }

    @CacheEvict(value = "languageAnalytics", key = "#username.toLowerCase()")
    public LanguageAnalytics refreshLanguageDistribution(String username) {
        logger.info("Evicting cache and recomputing language analytics for: {}", username);
        return computeAnalytics(username);
    }

    private LanguageAnalytics computeAnalytics(String username) {
        LanguageAnalytics analytics = analyticsRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new LanguageAnalytics());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=created&per_page=30";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> rawRepos = reposRes.getBody();

        if (rawRepos == null) {
            throw new RuntimeException("Unable to fetch repositories for user: " + username);
        }

        Map<String, Long> langBytesMap = new HashMap<>();
        Map<String, List<String>> langProjectsMap = new HashMap<>();
        Map<String, Map<String, Integer>> yearLangCounts = new TreeMap<>(Collections.reverseOrder());
        Map<String, Integer> yearTotalRepos = new TreeMap<>(Collections.reverseOrder());

        long grandTotalBytes = 0;
        int scannedRepos = 0;

        for (Map<String, Object> repo : rawRepos) {
            if (Boolean.TRUE.equals(repo.get("fork"))) continue;
            if (scannedRepos >= 15) break; // Scan up to 15 primary repositories

            String repoName = (String) repo.get("name");
            String createdAt = (String) repo.get("created_at");
            String year = (createdAt != null && createdAt.length() >= 4) ? createdAt.substring(0, 4) : "Unknown";

            // Fetch exact byte-level language breakdown per repository
            Map<String, Integer> repoLangBytes = fetchRepoLanguageBytes(username, repoName, entity);
            if (repoLangBytes.isEmpty() && repo.get("language") != null) {
                repoLangBytes = Map.of((String) repo.get("language"), 1000);
            }

            for (Map.Entry<String, Integer> entry : repoLangBytes.entrySet()) {
                String lang = entry.getKey();
                long bytes = entry.getValue().longValue();

                langBytesMap.put(lang, langBytesMap.getOrDefault(lang, 0L) + bytes);
                grandTotalBytes += bytes;

                langProjectsMap.computeIfAbsent(lang, k -> new ArrayList<>());
                if (!langProjectsMap.get(lang).contains(repoName)) {
                    langProjectsMap.get(lang).add(repoName);
                }
            }

            // Timeline aggregation by creation year
            String primaryLang = (String) repo.get("language");
            if (primaryLang != null) {
                yearTotalRepos.put(year, yearTotalRepos.getOrDefault(year, 0) + 1);
                yearLangCounts.computeIfAbsent(year, k -> new HashMap<>());
                Map<String, Integer> counts = yearLangCounts.get(year);
                counts.put(primaryLang, counts.getOrDefault(primaryLang, 0) + 1);
            }

            scannedRepos++;
        }

        // Build sorted LanguageStatItems
        List<LanguageStatItem> statItems = new ArrayList<>();
        for (Map.Entry<String, Long> entry : langBytesMap.entrySet()) {
            String lang = entry.getKey();
            long bytes = entry.getValue();
            double pct = grandTotalBytes > 0 ? Math.round((bytes * 1000.0) / grandTotalBytes) / 10.0 : 0.0;
            List<String> projects = langProjectsMap.getOrDefault(lang, Collections.emptyList());

            statItems.add(new LanguageStatItem(
                    lang,
                    pct,
                    bytes,
                    projects.size(),
                    String.join(", ", projects)
            ));
        }

        statItems.sort((a, b) -> Double.compare(b.getPercentage(), a.getPercentage()));

        // Build Timeline Points
        List<LanguageTimelinePoint> timelinePoints = new ArrayList<>();
        for (String year : yearTotalRepos.keySet()) {
            Map<String, Integer> counts = yearLangCounts.getOrDefault(year, Collections.emptyMap());
            String topYearLang = counts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("Multiple");

            List<String> parts = new ArrayList<>();
            counts.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .forEach(e -> parts.add(e.getKey() + " (" + e.getValue() + ")"));

            timelinePoints.add(new LanguageTimelinePoint(
                    year,
                    yearTotalRepos.get(year),
                    topYearLang,
                    String.join(", ", parts)
            ));
        }

        analytics.setGithubUsername(username);
        analytics.setTotalRepositoriesScanned(scannedRepos);
        analytics.setMostUsedLanguage(!statItems.isEmpty() ? statItems.get(0).getLanguageName() : "N/A");
        analytics.setMostUsedPercentage(!statItems.isEmpty() ? statItems.get(0).getPercentage() : 0.0);
        analytics.setCodeVolumeDisclaimer("Important Distinction: GitHub language statistics reflect raw repository code volume (in bytes) and file composition—they do not automatically measure a developer's architectural proficiency or problem-solving depth.");
        analytics.setLanguageStats(statItems);
        analytics.setTimeline(timelinePoints);
        analytics.setAnalyzedAt(LocalDateTime.now().toString());

        return analyticsRepository.save(analytics);
    }

    private Map<String, Integer> fetchRepoLanguageBytes(String username, String repoName, HttpEntity<String> entity) {
        try {
            String url = githubApiUrl + "/repos/" + username + "/" + repoName + "/languages";
            ResponseEntity<Map> res = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            return res.getBody() != null ? res.getBody() : Collections.emptyMap();
        } catch (Exception e) {
            return Collections.emptyMap();
        }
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
