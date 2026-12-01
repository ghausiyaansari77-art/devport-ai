package com.devport.devport_backend.service;

import com.devport.devport_backend.model.PortfolioGovernanceProfile;
import com.devport.devport_backend.model.RecruiterInquiryMessage;
import com.devport.devport_backend.repository.PortfolioGovernanceRepository;
import com.devport.devport_backend.repository.RecruiterInquiryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class PortfolioConnectAndSeoService {

    @Autowired
    private PortfolioGovernanceRepository governanceRepository;

    @Autowired
    private RecruiterInquiryRepository inquiryRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Map<String, Object> getConnectAndSeoState(String username) {
        String cleanUser = username.trim();
        PortfolioGovernanceProfile gov = governanceRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> createDefaultGovernance(cleanUser));

        List<RecruiterInquiryMessage> inbox = inquiryRepository.findByTargetGithubUsernameIgnoreCaseOrderByIdDesc(cleanUser);

        // Compute SEO & Performance Readiness Score
        int seoScore = 50;
        if (gov.getSeoTitle() != null && gov.getSeoTitle().length() >= 15) seoScore += 15;
        if (gov.getSeoDescription() != null && gov.getSeoDescription().length() >= 30) seoScore += 15;
        if (gov.getOgPreviewImageUrl() != null && !gov.getOgPreviewImageUrl().isBlank()) seoScore += 10;
        if (Boolean.TRUE.equals(gov.getAllowSearchIndexing())) seoScore += 10;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("governance", gov);
        payload.put("inquiries", inbox);
        payload.put("seoReadinessScore", Math.min(100, seoScore));
        payload.put("robotsMetaTag", Boolean.TRUE.equals(gov.getAllowSearchIndexing()) ? "index, follow" : "noindex, nofollow");
        payload.put("performanceMetrics", Map.of(
                "imageOptimization", "WebP / Avatar CDN + Native Lazy Loading Active",
                "scriptStrategy", "Modular Code-Split Bundle + Cookieless Telemetry",
                "estimatedLighthouseSeo", Math.min(100, seoScore)
        ));
        return payload;
    }

    public Map<String, Object> updateGovernanceAndSeo(String username, Map<String, Object> updates) {
        String cleanUser = username.trim();
        PortfolioGovernanceProfile gov = governanceRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> createDefaultGovernance(cleanUser));

        if (updates.containsKey("availabilityStatus")) gov.setAvailabilityStatus(String.valueOf(updates.get("availabilityStatus")));
        if (updates.containsKey("showPublicEmail")) gov.setShowPublicEmail(Boolean.TRUE.equals(updates.get("showPublicEmail")));
        if (updates.containsKey("allowContactForm")) gov.setAllowContactForm(Boolean.TRUE.equals(updates.get("allowContactForm")));
        if (updates.containsKey("allowResumeDownload")) gov.setAllowResumeDownload(Boolean.TRUE.equals(updates.get("allowResumeDownload")));
        if (updates.containsKey("publicEmail")) gov.setPublicEmail(String.valueOf(updates.get("publicEmail")));
        if (updates.containsKey("linkedinUrl")) gov.setLinkedinUrl(String.valueOf(updates.get("linkedinUrl")));

        if (updates.containsKey("seoTitle")) gov.setSeoTitle(String.valueOf(updates.get("seoTitle")));
        if (updates.containsKey("seoDescription")) gov.setSeoDescription(String.valueOf(updates.get("seoDescription")));
        if (updates.containsKey("ogPreviewImageUrl")) gov.setOgPreviewImageUrl(String.valueOf(updates.get("ogPreviewImageUrl")));
        if (updates.containsKey("allowSearchIndexing")) gov.setAllowSearchIndexing(Boolean.TRUE.equals(updates.get("allowSearchIndexing")));

        gov.setUpdatedAt(LocalDateTime.now().format(FMT));
        governanceRepository.save(gov);
        return getConnectAndSeoState(cleanUser);
    }

    public Map<String, Object> submitRecruiterInquiry(String targetUsername, Map<String, String> body) {
        String cleanUser = targetUsername.trim();
        PortfolioGovernanceProfile gov = governanceRepository.findByGithubUsernameIgnoreCase(cleanUser)
                .orElseGet(() -> createDefaultGovernance(cleanUser));

        if (Boolean.FALSE.equals(gov.getAllowContactForm()) || "Not Currently Available".equalsIgnoreCase(gov.getAvailabilityStatus())) {
            throw new RuntimeException("Developer has currently disabled incoming recruiter inquiries.");
        }

        RecruiterInquiryMessage msg = new RecruiterInquiryMessage();
        msg.setTargetGithubUsername(cleanUser);
        msg.setSenderName(body.getOrDefault("senderName", "Recruiter").trim());
        msg.setSenderEmail(body.getOrDefault("senderEmail", "").trim());
        msg.setCompanyOrOrg(body.getOrDefault("companyOrOrg", "Hiring Team").trim());
        msg.setOpportunityType(body.getOrDefault("opportunityType", "Full-Time Role").trim());
        msg.setMessageBody(body.getOrDefault("messageBody", "").trim());
        msg.setStatus("NEW");
        msg.setSentAt(LocalDateTime.now().format(FMT));
        inquiryRepository.save(msg);

        return getConnectAndSeoState(cleanUser);
    }

    public Map<String, Object> markInquiryRead(String username, Long inquiryId) {
        inquiryRepository.findById(inquiryId).ifPresent(m -> {
            m.setStatus("READ");
            inquiryRepository.save(m);
        });
        return getConnectAndSeoState(username.trim());
    }

    // FEATURE 40: Dynamic XML Sitemap Generator for Search Engine Crawlers
    public String generateDynamicXmlSitemap(String baseOrigin) {
        List<PortfolioGovernanceProfile> indexable = governanceRepository.findByAllowSearchIndexingTrue();
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://sitemaps.org\">\n");
        xml.append("  <url>\n    <loc>").append(baseOrigin).append("/</loc>\n    <changefreq>daily</changefreq>\n    <priority>1.0</priority>\n  </url>\n");

        for (PortfolioGovernanceProfile p : indexable) {
            xml.append("  <url>\n")
               .append("    <loc>").append(baseOrigin).append("/u/").append(p.getGithubUsername().toLowerCase()).append("</loc>\n")
               .append("    <lastmod>").append(LocalDate.now()).append("</lastmod>\n")
               .append("    <changefreq>weekly</changefreq>\n")
               .append("    <priority>0.85</priority>\n")
               .append("  </url>\n");
        }
        xml.append("</urlset>");
        return xml.toString();
    }

    private PortfolioGovernanceProfile createDefaultGovernance(String cleanUser) {
        PortfolioGovernanceProfile fresh = new PortfolioGovernanceProfile();
        fresh.setGithubUsername(cleanUser);
        fresh.setAvailabilityStatus("Open to Opportunities");
        fresh.setShowPublicEmail(true);
        fresh.setAllowContactForm(true);
        fresh.setAllowResumeDownload(true);
        fresh.setPublicEmail(cleanUser + "@github.dev");
        fresh.setLinkedinUrl("https://linkedin.com" + cleanUser);
        fresh.setSeoTitle(cleanUser + " — Full Stack Software Engineer Portfolio");
        fresh.setSeoDescription("Explore verified GitHub projects, technical skill scores, and engineering resume for @" + cleanUser + ".");
        fresh.setOgPreviewImageUrl("https://github.com" + cleanUser + ".png");
        fresh.setAllowSearchIndexing(true);
        fresh.setUpdatedAt(LocalDateTime.now().format(FMT));
        return governanceRepository.save(fresh);
    }
}
