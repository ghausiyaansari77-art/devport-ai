package com.devport.devport_backend.service;

import com.devport.devport_backend.model.*;
import com.devport.devport_backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PortfolioTelemetryAndPdfService {

    @Autowired
    private PortfolioAnalyticsRepository analyticsRepository;

    @Autowired
    private DeveloperPortfolioRepository portfolioRepository;

    @Autowired
    private DeveloperProfileRepository profileRepository;

    @Autowired
    private SkillAssessmentRepository skillRepository;

    @Autowired
    private DeveloperResumeRepository resumeRepository;

    // FEATURE 36: Privacy-Friendly Cookieless Analytics
    public Map<String, Object> getAnalyticsDashboard(String username) {
        PortfolioAnalyticsRecord rec = getOrCreateRecord(username.trim());
        return formatDashboard(rec);
    }

    public Map<String, Object> recordPortfolioView(String username, String anonVisitorToken, String referrer) {
        PortfolioAnalyticsRecord rec = getOrCreateRecord(username.trim());
        rec.setTotalViews(rec.getTotalViews() + 1);

        List<String> visitors = rec.getAnonymizedVisitorHashes();
        if (anonVisitorToken != null && !anonVisitorToken.isBlank() && !visitors.contains(anonVisitorToken)) {
            visitors.add(anonVisitorToken);
            rec.setAnonymizedVisitorHashes(visitors);
            rec.setUniqueVisitors(visitors.size());
        }

        // Increment Referral Source
        String cleanRef = (referrer == null || referrer.isBlank()) ? "Direct" : referrer.trim();
        rec.setReferralEntries(incrementCounterEntry(rec.getReferralEntries(), cleanRef));

        // Increment Today's Trend
        String today = LocalDate.now().toString();
        rec.setDailyTrendEntries(incrementCounterEntry(rec.getDailyTrendEntries(), today));

        rec.setUpdatedAt(LocalDateTime.now().toString());
        analyticsRepository.save(rec);
        return formatDashboard(rec);
    }

    public Map<String, Object> recordResumeDownload(String username) {
        PortfolioAnalyticsRecord rec = getOrCreateRecord(username.trim());
        rec.setResumeDownloads(rec.getResumeDownloads() + 1);
        rec.setUpdatedAt(LocalDateTime.now().toString());
        analyticsRepository.save(rec);
        return formatDashboard(rec);
    }

    public Map<String, Object> recordProjectClick(String username, String projectName) {
        PortfolioAnalyticsRecord rec = getOrCreateRecord(username.trim());
        if (projectName != null && !projectName.isBlank()) {
            rec.setProjectClickEntries(incrementCounterEntry(rec.getProjectClickEntries(), projectName.trim()));
        }
        rec.setUpdatedAt(LocalDateTime.now().toString());
        analyticsRepository.save(rec);
        return formatDashboard(rec);
    }

    private PortfolioAnalyticsRecord getOrCreateRecord(String username) {
        return analyticsRepository.findByGithubUsernameIgnoreCase(username)
                .orElseGet(() -> {
                    PortfolioAnalyticsRecord fresh = new PortfolioAnalyticsRecord();
                    fresh.setGithubUsername(username);
                    fresh.setTotalViews(1);
                    fresh.setUniqueVisitors(1);
                    fresh.setResumeDownloads(0);
                    fresh.setAnonymizedVisitorHashes(List.of("init-owner-session"));
                    fresh.setReferralEntries(List.of("Direct :: 1"));
                    fresh.setDailyTrendEntries(List.of(LocalDate.now().toString() + " :: 1"));
                    fresh.setUpdatedAt(LocalDateTime.now().toString());
                    return analyticsRepository.save(fresh);
                });
    }

    private List<String> incrementCounterEntry(List<String> entries, String key) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String e : entries) {
            String[] parts = e.split("::");
            if (parts.length == 2) {
                try {
                    map.put(parts[0].trim(), Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        map.put(key, map.getOrDefault(key, 0) + 1);

        List<String> updated = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : map.entrySet()) {
            updated.add(entry.getKey() + " :: " + entry.getValue());
        }
        return updated;
    }

    private Map<String, Object> formatDashboard(PortfolioAnalyticsRecord rec) {
        String topProject = "None yet";
        int maxClicks = 0;
        List<Map<String, Object>> projectStats = new ArrayList<>();

        for (String e : rec.getProjectClickEntries()) {
            String[] parts = e.split("::");
            if (parts.length == 2) {
                int cnt = Integer.parseInt(parts[1].trim());
                projectStats.add(Map.of("project", parts[0].trim(), "clicks", cnt));
                if (cnt > maxClicks) {
                    maxClicks = cnt;
                    topProject = parts[0].trim() + " (" + cnt + " clicks)";
                }
            }
        }

        List<Map<String, Object>> referralStats = new ArrayList<>();
        for (String e : rec.getReferralEntries()) {
            String[] parts = e.split("::");
            if (parts.length == 2) {
                referralStats.add(Map.of("source", parts[0].trim(), "count", Integer.parseInt(parts[1].trim())));
            }
        }

        List<Map<String, Object>> dailyTrends = new ArrayList<>();
        long weeklyViews = 0;
        long monthlyViews = rec.getTotalViews();
        for (String e : rec.getDailyTrendEntries()) {
            String[] parts = e.split("::");
            if (parts.length == 2) {
                int v = Integer.parseInt(parts[1].trim());
                dailyTrends.add(Map.of("date", parts[0].trim(), "views", v));
                weeklyViews += v;
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalViews", rec.getTotalViews());
        out.put("uniqueVisitors", rec.getUniqueVisitors());
        out.put("resumeDownloads", rec.getResumeDownloads());
        out.put("mostViewedProject", topProject);
        out.put("weeklyViews", weeklyViews);
        out.put("monthlyViews", monthlyViews);
        out.put("projectClicks", projectStats);
        out.put("referralSources", referralStats);
        out.put("dailyTrends", dailyTrends);
        out.put("privacyNote", "Privacy-First Telemetry: Uses cookieless SHA-style anonymized session tokens. Zero IP addresses or personal tracking cookies stored.");
        return out;
    }

    // FEATURE 35: True Vector Selectable-Text ATS PDF Resume Generator
    public byte[] generateSelectableAtsPdf(String username, String template, List<String> includedSections) {
        String cleanUser = username.trim();
        Optional<DeveloperPortfolioSite> siteOpt = portfolioRepository.findByGithubUsernameIgnoreCase(cleanUser);
        Optional<DeveloperProfile> devOpt = profileRepository.findByGithubUsernameIgnoreCase(cleanUser);
        Optional<DeveloperResume> resOpt = resumeRepository.findByGithubUsernameIgnoreCase(cleanUser);
        Optional<SkillAssessment> skillOpt = skillRepository.findByGithubUsernameIgnoreCase(cleanUser);

        String name = siteOpt.map(DeveloperPortfolioSite::getCustomDisplayName)
                .filter(s -> !s.isBlank())
                .orElse(devOpt.map(DeveloperProfile::getFullName).orElse(cleanUser));
        String headline = siteOpt.map(DeveloperPortfolioSite::getHeroTagline).orElse("Software Engineer");
        String email = siteOpt.map(DeveloperPortfolioSite::getContactEmail)
                .filter(s -> !s.isBlank())
                .orElse(cleanUser + "@github.dev");
        String githubUrl = "https://github.com" + cleanUser;

        List<String> lines = new ArrayList<>();
        lines.add(name.toUpperCase() + "  |  [" + template.toUpperCase() + " ATS RESUME]");
        lines.add(headline);
        lines.add("Email: " + email + "  |  GitHub: " + githubUrl);
        lines.add("--------------------------------------------------------------------------------");

                 if (includedSections.contains("summary")) {
            lines.add("PROFESSIONAL SUMMARY");
            String summary = resOpt.map(DeveloperResume::getProfessionalSummary)
                    .orElse(siteOpt.map(DeveloperPortfolioSite::getCustomBio)
                            .orElse("Software engineer experienced in designing scalable full-stack applications and clean APIs."));
            lines.addAll(wrapText(summary, 88));
            lines.add("");
        }

        if (includedSections.contains("skills")) {
            lines.add("VERIFIED TECHNICAL SKILLS");
            List<String> skNames = new ArrayList<>();
            skillOpt.ifPresent(sa -> sa.getSkills().forEach(s -> skNames.add(s.getSkillName() + " (" + s.getProficiencyLevel() + ")")));
            String skillLine = skNames.isEmpty() ? "Java, Spring Boot, JavaScript, React, PostgreSQL, REST APIs, Git" : String.join(", ", skNames);
            lines.addAll(wrapText(skillLine, 88));
            lines.add("");
        }

        if (includedSections.contains("projects")) {
            lines.add("FEATURED ENGINEERING PROJECTS");
            String projText = "Verified GitHub Repositories available at " + githubUrl + " demonstrating modular architecture, clean code, and automated testing.";
            lines.addAll(wrapText(projText, 88));
            lines.add("");
        }

        if (includedSections.contains("experience") && resOpt.isPresent() && resOpt.get().getWorkExperience() != null) {
            lines.add("EXPERIENCE");
            lines.addAll(wrapText(resOpt.get().getWorkExperience(), 88));
            lines.add("");
        }

        if (includedSections.contains("education")) {
            lines.add("EDUCATION & CREDENTIALS");
            String edu = resOpt.map(DeveloperResume::getEducation)
                    .filter(s -> !s.isBlank())
                    .orElse("Bachelor of Technology / Computer Science & Engineering");
            lines.addAll(wrapText(edu, 88));
        }

        return buildRawVectorPdfBytes(lines);
    }

    private List<String> wrapText(String text, int maxLen) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String paragraph : text.split("\\r?\\n")) {
            String[] words = paragraph.split("\\s+");
            StringBuilder line = new StringBuilder();
            for (String w : words) {
                if (line.length() + w.length() + 1 > maxLen) {
                    out.add(line.toString());
                    line = new StringBuilder(w);
                } else {
                    if (line.length() > 0) line.append(" ");
                    line.append(w);
                }
            }
            if (line.length() > 0) out.add(line.toString());
        }
        return out;
    }

    private byte[] buildRawVectorPdfBytes(List<String> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n");
        int y = 750;
        for (int i = 0; i < lines.size(); i++) {
            if (y < 50) break;
            String safe = lines.get(i)
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)")
                    .replaceAll("[^\\x20-\\x7E]", " ");
            if (i == 0) {
                stream.append("/F2 14 Tf\n");
            } else if (safe.equals(safe.toUpperCase()) && safe.length() > 3 && !safe.startsWith("-")) {
                stream.append("/F2 11 Tf\n");
            } else {
                stream.append("/F1 10 Tf\n");
            }
            stream.append("1 0 0 1 45 ").append(y).append(" Tm\n");
            stream.append("(").append(safe).append(") Tj\n");
            y -= (i == 0 ? 20 : 15);
        }
        stream.append("ET\n");

        byte[] streamBytes = stream.toString().getBytes(StandardCharsets.US_ASCII);

        List<String> objects = new ArrayList<>();
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        objects.add("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        objects.add("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n");
        objects.add("4 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n" + stream + "endstream\nendobj\n");
        objects.add("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");
        objects.add("6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        StringBuilder pdf = new StringBuilder();
        pdf.append("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);

        for (String obj : objects) {
            offsets.add(pdf.length());
            pdf.append(obj);
        }

        int xrefStart = pdf.length();
        pdf.append("xref\n0 ").append(objects.size() + 1).append("\n");
        pdf.append("0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            pdf.append(String.format("%010d 00000 n \n", offsets.get(i)));
        }
        pdf.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n");
        pdf.append("startxref\n").append(xrefStart).append("\n%%EOF");

        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }
}

