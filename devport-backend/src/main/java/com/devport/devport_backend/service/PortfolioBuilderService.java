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
public class PortfolioBuilderService {

    @Autowired
    private DeveloperPortfolioRepository portfolioRepository;
  

        @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @jakarta.annotation.PostConstruct
    public void ensurePortfolioSchemaColumns() {
        try {
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS public_visible BOOLEAN DEFAULT TRUE");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS custom_slug VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS seo_title VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS seo_description VARCHAR(500)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS profile_layout VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS custom_display_name VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS custom_bio VARCHAR(2000)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS featured_repos_csv VARCHAR(1000)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS section_order_csv VARCHAR(255)");
            jdbcTemplate.execute("ALTER TABLE developer_portfolio_sites ADD COLUMN IF NOT EXISTS hidden_sections_csv VARCHAR(255)");
        } catch (Exception ignored) {
        }
    }


    @Autowired
    private DeveloperProfileRepository profileRepository;

    @Autowired
    private ExecutiveBioRepository bioRepository;

    @Autowired
    private SkillAssessmentRepository skillRepository;

    @Autowired
    private DeveloperResumeRepository resumeRepository;

    @Value("${github.api.url:https://github.com}")
    private String githubApiUrl;

    @Value("${github.api.token:}")
    private String githubApiToken;

    private final RestTemplate restTemplate = new RestTemplate();

    public Map<String, Object> buildFullPortfolio(String username) {
        String cleanUser = username.trim();

        DeveloperPortfolioSite config = portfolioRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> createDefaultSite(cleanUser));

        return assemblePortfolioPayload(config);
    }

    // FEATURE 34: Public Slug Lookup with Privacy Enforcement
    public Map<String, Object> getPublicPortfolioBySlug(String slug) {
        String cleanSlug = slug.trim().toLowerCase();
        DeveloperPortfolioSite config = portfolioRepository.findByCustomSlugIgnoreCase(cleanSlug)
                .orElseGet(() -> portfolioRepository.findByGithubUsernameIgnoreCase(cleanSlug)
                        .orElseGet(() -> createDefaultSite(cleanSlug)));

        if (Boolean.FALSE.equals(config.getPublicVisible())){

            throw new RuntimeException("This developer portfolio is currently set to Private by its owner.");
        }

        return assemblePortfolioPayload(config);
    }

    private DeveloperPortfolioSite createDefaultSite(String cleanUser) {
        DeveloperPortfolioSite fresh = new DeveloperPortfolioSite();
        fresh.setGithubUsername(cleanUser);
        fresh.setCustomSlug(cleanUser.toLowerCase());
        fresh.setPublicVisible(true);
        fresh.setSelectedTheme("maang-dark");
        fresh.setCustomAccentHex("#10b981");
        fresh.setProfileLayout("classic-split");
        fresh.setHeroTagline("Full Stack Software Engineer • Building Scalable Systems");
        fresh.setSectionOrderCsv("bio,skills,languages,projects,resume,contact");
        fresh.setHiddenSectionsCsv("");
        fresh.setWebsiteUrl("https://github.com" + cleanUser);
        fresh.setSeoTitle(cleanUser + " — Software Engineering Portfolio");
        fresh.setSeoDescription(
                "Verified technical skills, engineering projects, and developer credentials for @" + cleanUser);
        fresh.setUpdatedAt(LocalDateTime.now().toString());
        return portfolioRepository.save(fresh);
    }

    private Map<String, Object> assemblePortfolioPayload(DeveloperPortfolioSite config) {
        String cleanUser = config.getGithubUsername();
        Optional<DeveloperProfile> devOpt = profileRepository.findByGithubUsernameIgnoreCase(cleanUser);

        String displayName = (config.getCustomDisplayName() != null && !config.getCustomDisplayName().isBlank())
                ? config.getCustomDisplayName()
                : devOpt.map(DeveloperProfile::getFullName).orElse(cleanUser);

        Map<String, Object> heroStats = new LinkedHashMap<>();
        heroStats.put("githubUsername", cleanUser);
        heroStats.put("fullName", displayName);
        heroStats.put("avatarUrl",
                devOpt.map(DeveloperProfile::getAvatarUrl).orElse("https://github.com" + cleanUser + ".png"));
        heroStats.put("location", devOpt.map(DeveloperProfile::getLocation).orElse("Remote / Global"));
        heroStats.put("publicReposCount", devOpt.map(DeveloperProfile::getPublicReposCount).orElse(12));
        heroStats.put("followersCount", devOpt.map(DeveloperProfile::getFollowersCount).orElse(0));
        heroStats.put("healthScore", devOpt.map(DeveloperProfile::getProfileHealthScore).orElse(75));

        String profBio = (config.getCustomBio() != null && !config.getCustomBio().isBlank())
                ? config.getCustomBio()
                : bioRepository.findByGithubUsernameIgnoreCase(cleanUser)
                        .map(ExecutiveBioProfile::getProfessionalBio)
                        .orElse(devOpt.map(DeveloperProfile::getBio).orElse(
                                "Software developer focused on clean architecture and production-grade software engineering."));

        List<Map<String, Object>> skillsList = new ArrayList<>();
        skillRepository.findByGithubUsernameIgnoreCase(cleanUser).ifPresent(sa -> {
            for (SkillItem item : sa.getSkills()) {
                skillsList.add(Map.of(
                        "name", item.getSkillName(),
                        "score", item.getEstimatedScore(),
                        "level", item.getProficiencyLevel()));
            }
        });

        List<Map<String, Object>> allAvailableProjects = new ArrayList<>();
        Map<String, Integer> langCounts = new LinkedHashMap<>();
        int totalStars = 0;

        try {
            HttpEntity<String> entity = new HttpEntity<>(createGitHubHeaders());
            String url = githubApiUrl + "/users/" + cleanUser + "/repos?sort=updated&per_page=15";
            ResponseEntity<List> res = restTemplate.exchange(url, HttpMethod.GET, entity, List.class);
            List<Map<String, Object>> repos = res.getBody() != null ? res.getBody() : Collections.emptyList();

            for (Map<String, Object> r : repos) {
                if (Boolean.TRUE.equals(r.get("fork")))
                    continue;
                String lang = r.get("language") != null ? r.get("language").toString() : "Other";
                langCounts.put(lang, langCounts.getOrDefault(lang, 0) + 1);
                int stars = r.get("stargazers_count") instanceof Number
                        ? ((Number) r.get("stargazers_count")).intValue()
                        : 0;
                totalStars += stars;

                Map<String, Object> proj = new LinkedHashMap<>();
                proj.put("name", r.get("name"));
                proj.put("description", r.get("description") != null ? r.get("description")
                        : "Production software repository engineered with " + lang + ".");
                proj.put("language", lang);
                proj.put("stars", stars);
                proj.put("htmlUrl", r.get("html_url"));
                allAvailableProjects.add(proj);
            }
        } catch (Exception ignored) {
        }
        heroStats.put("totalStars", totalStars);
        if (heroStats.get("publicReposCount").equals(12) && !allAvailableProjects.isEmpty()) {
            heroStats.put("publicReposCount", allAvailableProjects.size());
        }

        List<Map<String, Object>> featuredProjects = new ArrayList<>();
        if (config.getFeaturedReposCsv() != null && !config.getFeaturedReposCsv().isBlank()) {
            Set<String> chosen = new HashSet<>();
            for (String s : config.getFeaturedReposCsv().split(",")) {
                if (!s.trim().isEmpty())
                    chosen.add(s.trim().toLowerCase());
            }
            for (Map<String, Object> p : allAvailableProjects) {
                if (chosen.contains(p.get("name").toString().toLowerCase())) {
                    featuredProjects.add(p);
                }
            }
        }
        if (featuredProjects.isEmpty()) {
            featuredProjects = allAvailableProjects.size() > 6 ? allAvailableProjects.subList(0, 6)
                    : allAvailableProjects;
        }

        DeveloperResume resume = resumeRepository.findByGithubUsernameIgnoreCase(cleanUser).orElse(null);

        Map<String, Object> portfolio = new LinkedHashMap<>();
        portfolio.put("config", config);
        portfolio.put("hero", heroStats);
        portfolio.put("professionalBio", profBio);
        portfolio.put("skills", skillsList);
        portfolio.put("languageDistribution", langCounts);
        portfolio.put("allAvailableProjects", allAvailableProjects);
        portfolio.put("featuredProjects", featuredProjects);
        portfolio.put("resume", resume);
        return portfolio;
    }

    public Map<String, Object> saveThemeAndBranding(String username, Map<String, Object> updates) {
        String cleanUser = username.trim();
        DeveloperPortfolioSite config = portfolioRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> createDefaultSite(cleanUser));

        if (updates.containsKey("customSlug") && updates.get("customSlug") != null) {
            String desiredSlug = updates.get("customSlug").toString().trim().toLowerCase().replaceAll("[^a-z0-9-]",
                    "-");
            if (!desiredSlug.isEmpty()) {
                Optional<DeveloperPortfolioSite> conflict = portfolioRepository.findByCustomSlugIgnoreCase(desiredSlug);
                if (conflict.isPresent() && !conflict.get().getGithubUsername().equalsIgnoreCase(cleanUser)) {
                    throw new RuntimeException(
                            "Custom slug '" + desiredSlug + "' is already claimed by another developer.");
                }
                config.setCustomSlug(desiredSlug);
            }
        }

        if (updates.containsKey("publicVisible"))
            config.setPublicVisible(Boolean.TRUE.equals(updates.get("publicVisible")));
        if (updates.containsKey("seoTitle"))
            config.setSeoTitle((String) updates.get("seoTitle"));
        if (updates.containsKey("seoDescription"))
            config.setSeoDescription((String) updates.get("seoDescription"));
        if (updates.containsKey("selectedTheme"))
            config.setSelectedTheme((String) updates.get("selectedTheme"));
        if (updates.containsKey("customAccentHex"))
            config.setCustomAccentHex((String) updates.get("customAccentHex"));
        if (updates.containsKey("profileLayout"))
            config.setProfileLayout((String) updates.get("profileLayout"));
        if (updates.containsKey("customDisplayName"))
            config.setCustomDisplayName((String) updates.get("customDisplayName"));
        if (updates.containsKey("heroTagline"))
            config.setHeroTagline((String) updates.get("heroTagline"));
        if (updates.containsKey("customBio"))
            config.setCustomBio((String) updates.get("customBio"));

        if (updates.containsKey("featuredReposCsv"))
            config.setFeaturedReposCsv((String) updates.get("featuredReposCsv"));
        if (updates.containsKey("sectionOrderCsv"))
            config.setSectionOrderCsv((String) updates.get("sectionOrderCsv"));
        if (updates.containsKey("hiddenSectionsCsv"))
            config.setHiddenSectionsCsv((String) updates.get("hiddenSectionsCsv"));

        if (updates.containsKey("contactEmail"))
            config.setContactEmail((String) updates.get("contactEmail"));
        if (updates.containsKey("linkedinUrl"))
            config.setLinkedinUrl((String) updates.get("linkedinUrl"));
        if (updates.containsKey("twitterUrl"))
            config.setTwitterUrl((String) updates.get("twitterUrl"));
        if (updates.containsKey("websiteUrl"))
            config.setWebsiteUrl((String) updates.get("websiteUrl"));

        config.setUpdatedAt(LocalDateTime.now().toString());
        portfolioRepository.save(config);
        return assemblePortfolioPayload(config);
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
