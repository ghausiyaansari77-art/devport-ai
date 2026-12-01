package com.devport.devport_backend.service;

import com.devport.devport_backend.model.CodingActivityReport;
import com.devport.devport_backend.model.MonthlyActivityPoint;
import com.devport.devport_backend.model.WeeklyActivityPoint;
import com.devport.devport_backend.repository.CodingActivityRepository;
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
import java.time.format.TextStyle;
import java.util.*;

@Service
public class CodingActivityService {

    private static final Logger logger = LoggerFactory.getLogger(CodingActivityService.class);

    @Autowired
    private CodingActivityRepository activityRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    @Cacheable(value = "codingActivity", key = "#username.toLowerCase()", unless = "#result == null")
    public CodingActivityReport analyzeCodingActivity(String username) {
        logger.info("Analyzing public coding activity & commit trends for: {}", username);
        return computeActivityReport(username);
    }

    @CacheEvict(value = "codingActivity", key = "#username.toLowerCase()")
    public CodingActivityReport refreshCodingActivity(String username) {
        logger.info("Refreshing coding activity report for: {}", username);
        return computeActivityReport(username);
    }

    private CodingActivityReport computeActivityReport(String username) {
        CodingActivityReport report = activityRepository.findByGithubUsernameIgnoreCase(username)
                .orElse(new CodingActivityReport());

        HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());

        // 1. Fetch Repositories to measure Active Repos & Update Frequency
        String reposUrl = githubApiUrl + "/users/" + username + "/repos?sort=pushed&per_page=50";
        ResponseEntity<List> reposRes = restTemplate.exchange(reposUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> repos = reposRes.getBody() != null ? reposRes.getBody() : Collections.emptyList();

        int totalPublicRepos = 0;
        int activeRepos90Days = 0;
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime latestPushTime = null;
        String latestPushedRepo = "None";

        for (Map<String, Object> repo : repos) {
            if (Boolean.TRUE.equals(repo.get("fork"))) continue;
            totalPublicRepos++;

            String pushedAtStr = (String) repo.get("pushed_at");
            if (pushedAtStr != null) {
                ZonedDateTime pushedTime = ZonedDateTime.parse(pushedAtStr);
                long daysSincePush = Duration.between(pushedTime, now).toDays();
                if (daysSincePush <= 90) {
                    activeRepos90Days++;
                }
                if (latestPushTime == null || pushedTime.isAfter(latestPushTime)) {
                    latestPushTime = pushedTime;
                    latestPushedRepo = (String) repo.get("name");
                }
            }
        }
        // 2. Fetch Public Events Stream (up to 100 recent events)
        String eventsUrl = githubApiUrl + "/users/" + username + "/events/public?per_page=100";
        ResponseEntity<List> eventsRes = restTemplate.exchange(eventsUrl, HttpMethod.GET, entity, List.class);
        List<Map<String, Object>> events = eventsRes.getBody() != null ? eventsRes.getBody() : Collections.emptyList();

        int totalRecentCommits = 0;
        Map<String, Integer> repoCommitWeights = new HashMap<>();
        Map<String, Integer> dayOfWeekCommits = new LinkedHashMap<>();
        for (String d : List.of("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")) {
            dayOfWeekCommits.put(d, 0);
        }

        Map<String, Integer> monthlyEvents = new TreeMap<>(Collections.reverseOrder());
        Map<String, Integer> monthlyCommits = new TreeMap<>(Collections.reverseOrder());

        for (Map<String, Object> event : events) {
            String type = (String) event.get("type");
            String createdAtStr = (String) event.get("created_at");
            Map<String, Object> repoObj = (Map<String, Object>) event.get("repo");
            String repoFullName = repoObj != null ? (String) repoObj.get("name") : "";
           String shortRepoName = repoFullName.contains("/") ? repoFullName.substring(repoFullName.indexOf("/") + 1) : repoFullName;

            if (createdAtStr != null) {
                ZonedDateTime eventTime = ZonedDateTime.parse(createdAtStr);
                if (latestPushTime == null || eventTime.isAfter(latestPushTime)) {
                    latestPushTime = eventTime;
                }

                String monthKey = createdAtStr.substring(0, 7); // YYYY-MM
                monthlyEvents.put(monthKey, monthlyEvents.getOrDefault(monthKey, 0) + 1);

                if ("PushEvent".equals(type)) {
                    Map<String, Object> payload = (Map<String, Object>) event.get("payload");
                    int commitSize = 1;
                    if (payload != null && payload.get("size") instanceof Integer) {
                        commitSize = (Integer) payload.get("size");
                    }
                    totalRecentCommits += commitSize;
                    repoCommitWeights.put(shortRepoName, repoCommitWeights.getOrDefault(shortRepoName, 0) + commitSize);

                    String dayShort = eventTime.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                    if (dayOfWeekCommits.containsKey(dayShort)) {
                        dayOfWeekCommits.put(dayShort, dayOfWeekCommits.get(dayShort) + commitSize);
                    }
                    monthlyCommits.put(monthKey, monthlyCommits.getOrDefault(monthKey, 0) + commitSize);
                }
            }
        }

        String mostActiveRepo = repoCommitWeights.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(latestPushedRepo);

        String lastActivityStr = formatRelativeTime(latestPushTime, now);

        double avgWeeklyCommits = Math.round((totalRecentCommits / 12.0) * 10.0) / 10.0;
        String frequencyLabel = totalRecentCommits >= 30 ? "High Activity" : totalRecentCommits >= 10 ? "Moderate Activity" : "Low / Periodic Activity";

        List<WeeklyActivityPoint> weeklyList = new ArrayList<>();
        for (Map.Entry<String, Integer> e : dayOfWeekCommits.entrySet()) {
            weeklyList.add(new WeeklyActivityPoint(e.getKey(), e.getValue()));
        }

        List<MonthlyActivityPoint> monthlyList = new ArrayList<>();
        for (String m : monthlyEvents.keySet()) {
            monthlyList.add(new MonthlyActivityPoint(m, monthlyEvents.get(m), monthlyCommits.getOrDefault(m, 0)));
        }

        report.setGithubUsername(username);
        report.setTotalPublicRepositories(totalPublicRepos);
        report.setActiveRepositoriesCount(activeRepos90Days);
        report.setRecentCommitsCount(totalRecentCommits);
        report.setLastActivityRelative(lastActivityStr);
        report.setMostActiveRepository(mostActiveRepo);
        report.setCommitFrequencySummary(frequencyLabel + " (~" + avgWeeklyCommits + " commits/week)");
        report.setRepoUpdateFrequency(activeRepos90Days + " of " + totalPublicRepos + " repos updated in last 90 days");
        report.setScopeDisclaimer("Note: Metrics reflect public GitHub events (last 90 days) and repository push history. Private repository contributions require authenticated GitHub OAuth access.");
        report.setWeeklyActivity(weeklyList);
        report.setMonthlyTrends(monthlyList);
        report.setAnalyzedAt(LocalDateTime.now().toString());

        return activityRepository.save(report);
    }

    private String formatRelativeTime(ZonedDateTime past, ZonedDateTime now) {
        if (past == null) return "No recent public activity";
        long hours = Duration.between(past, now).toHours();
        if (hours < 1) return "Just now";
        if (hours < 24) return hours + (hours == 1 ? " hour ago" : " hours ago");
        long days = Duration.between(past, now).toDays();
        if (days < 30) return days + (days == 1 ? " day ago" : " days ago");
        long months = days / 30;
        return months + (months == 1 ? " month ago" : " months ago");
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
