package com.devport.devport_backend.service;

import com.devport.devport_backend.model.PortfolioBrandingAssets;
import com.devport.devport_backend.repository.PortfolioBrandingAssetsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PortfolioAssetsService {

    @Autowired
    private PortfolioBrandingAssetsRepository assetsRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> getManagedAssets(String username) {
        String cleanUser = username.trim();
        List<Map<String, Object>> liveRepos = fetchAllGitHubRepos(cleanUser);

        PortfolioBrandingAssets assets = assetsRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> initializeDefaultAssets(cleanUser, liveRepos));

        return buildPayload(assets, liveRepos);
    }

    // FEATURE 37: Save Ordered, Pinned, Featured & Hidden Repositories
    public Map<String, Object> saveManagedRepositories(String username, List<Map<String, Object>> repoItems) {
        String cleanUser = username.trim();
        List<Map<String, Object>> liveRepos = fetchAllGitHubRepos(cleanUser);
        PortfolioBrandingAssets assets = assetsRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> initializeDefaultAssets(cleanUser, liveRepos));

        List<String> serialized = new ArrayList<>();
        for (Map<String, Object> item : repoItems) {
            String name = String.valueOf(item.getOrDefault("name", "")).trim();
            if (name.isEmpty()) continue;
            boolean pinned = Boolean.TRUE.equals(item.get("pinned"));
            boolean hidden = Boolean.TRUE.equals(item.get("hidden"));
            serialized.add(name + " :: " + pinned + " :: " + hidden);
        }

        assets.setManagedRepoEntries(serialized);
        assets.setUpdatedAt(LocalDateTime.now().toString());
        assetsRepository.save(assets);

        return buildPayload(assets, liveRepos);
    }

    // FEATURE 38: Save & Validate Social & Competitive Coding Links
    public Map<String, Object> saveSocialLinks(String username, List<Map<String, Object>> linkItems) {
        String cleanUser = username.trim();
        List<Map<String, Object>> liveRepos = fetchAllGitHubRepos(cleanUser);
        PortfolioBrandingAssets assets = assetsRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> initializeDefaultAssets(cleanUser, liveRepos));

        List<String> serialized = new ArrayList<>();
        for (Map<String, Object> item : linkItems) {
            String platform = String.valueOf(item.getOrDefault("platform", "Website")).trim();
            String label = String.valueOf(item.getOrDefault("label", platform)).trim();
            String rawUrl = String.valueOf(item.getOrDefault("url", "")).trim();
            boolean visible = Boolean.TRUE.equals(item.get("visible"));

            if (rawUrl.isEmpty()) continue;
            String validatedUrl = validateAndNormalizeUrl(rawUrl, platform);
            serialized.add(platform + " :: " + label + " :: " + validatedUrl + " :: " + visible);
        }

        assets.setSocialLinkEntries(serialized);
        assets.setUpdatedAt(LocalDateTime.now().toString());
        assetsRepository.save(assets);

        return buildPayload(assets, liveRepos);
    }

    private String validateAndNormalizeUrl(String rawUrl, String platform) {
        String candidate = rawUrl.startsWith("http://") || rawUrl.startsWith("https://")
                ? rawUrl
                : "https://" + rawUrl;
        try {
            URI uri = new URI(candidate);
            if (uri.getHost() == null || !uri.getHost().contains(".")) {
                throw new IllegalArgumentException("Invalid domain");
            }
            return uri.toString();
        } catch (Exception e) {
            throw new RuntimeException("Invalid URL for " + platform + ": '" + rawUrl + "'. Please enter a valid web link.");
        }
    }

    private PortfolioBrandingAssets initializeDefaultAssets(String cleanUser, List<Map<String, Object>> liveRepos) {
        PortfolioBrandingAssets fresh = new PortfolioBrandingAssets();
        fresh.setGithubUsername(cleanUser);

        List<String> defaultRepos = new ArrayList<>();
        for (int i = 0; i < Math.min(5, liveRepos.size()); i++) {
            String rName = String.valueOf(liveRepos.get(i).get("name"));
            boolean pinned = (i == 0);
            defaultRepos.add(rName + " :: " + pinned + " :: false");
        }
        fresh.setManagedRepoEntries(defaultRepos);

        List<String> defaultSocials = new ArrayList<>();
        defaultSocials.add("GitHub :: GitHub Profile :: https://github.com" + cleanUser + " :: true");
        defaultSocials.add("LinkedIn :: LinkedIn :: https://linkedin.com" + cleanUser + " :: true");
        defaultSocials.add("LeetCode :: LeetCode :: https://leetcode.com" + cleanUser + " :: false");
        fresh.setSocialLinkEntries(defaultSocials);

        fresh.setUpdatedAt(LocalDateTime.now().toString());
        return assetsRepository.save(fresh);
    }

       private Map<String, Object> buildPayload(PortfolioBrandingAssets assets, List<Map<String, Object>> liveRepos) {
        Map<String, Map<String, Object>> repoLookup = new LinkedHashMap<>();
        for (Map<String, Object> r : liveRepos) {
            repoLookup.put(String.valueOf(r.get("name")).toLowerCase(), r);
        }

        List<Map<String, Object>> managedRepos = new ArrayList<>();
        Set<String> alreadyManaged = new HashSet<>();

        for (String entry : assets.getManagedRepoEntries()) {
            List<String> parts = Arrays.asList(entry.split("::"));
            if (parts.size() >= 3) {
                String name = parts.get(0).trim();
                boolean pinned = Boolean.parseBoolean(parts.get(1).trim());
                boolean hidden = Boolean.parseBoolean(parts.get(2).trim());
                alreadyManaged.add(name.toLowerCase());

                Map<String, Object> meta = repoLookup.getOrDefault(name.toLowerCase(), Map.of(
                        "name", name,
                        "description", "Featured software repository",
                        "language", "Code",
                        "stars", 0,
                        "htmlUrl", "https://github.com" + assets.getGithubUsername() + "/" + name
                ));

                Map<String, Object> row = new LinkedHashMap<>(meta);
                row.put("pinned", pinned);
                row.put("hidden", hidden);
                managedRepos.add(row);
            }
        }

        managedRepos.sort((a, b) -> Boolean.compare(Boolean.TRUE.equals(b.get("pinned")), Boolean.TRUE.equals(a.get("pinned"))));

        List<Map<String, Object>> availableToAdd = new ArrayList<>();
        for (Map<String, Object> r : liveRepos) {
            String rName = String.valueOf(r.get("name"));
            if (!alreadyManaged.contains(rName.toLowerCase())) {
                availableToAdd.add(r);
            }
        }

        List<Map<String, Object>> socialLinks = new ArrayList<>();
        for (String entry : assets.getSocialLinkEntries()) {
            List<String> parts = Arrays.asList(entry.split("::"));
            if (parts.size() >= 4) {
                Map<String, Object> sRow = new LinkedHashMap<>();
                sRow.put("platform", parts.get(0).trim());
                sRow.put("label", parts.get(1).trim());
                sRow.put("url", parts.get(2).trim());
                sRow.put("visible", Boolean.parseBoolean(parts.get(3).trim()));
                socialLinks.add(sRow);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("managedRepos", managedRepos);
        result.put("availableToAdd", availableToAdd);
        result.put("socialLinks", socialLinks);
        return result;
    }

       
    private List<Map<String, Object>> fetchAllGitHubRepos(String username) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + username + "/repos?sort=updated&per_page=20";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            List<Map<String, Object>> raw = res.getBody() != null ? res.getBody() : Collections.emptyList();
            for (Map<String, Object> r : raw) {
                if (Boolean.TRUE.equals(r.get("fork"))) continue;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", r.get("name"));
                item.put("description", r.get("description") != null ? r.get("description") : "Software engineering repository");
                item.put("language", r.get("language") != null ? r.get("language") : "Code");
                item.put("stars", r.get("stargazers_count") != null ? r.get("stargazers_count") : 0);
                item.put("htmlUrl", r.get("html_url"));
                out.add(item);
            }
        } catch (Exception ignored) {
        }
        return out;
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
