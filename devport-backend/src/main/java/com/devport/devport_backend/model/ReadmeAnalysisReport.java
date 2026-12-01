package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "readme_analysis_reports", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"githubUsername", "repoName"})
})
public class ReadmeAnalysisReport implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    @Column(nullable = false)
    private String repoName;

    private boolean readmeExists;
    private int readmeQualityScore; // 0 to 100

    // 8 Essential README Section Flags
    private boolean hasProjectDescription;
    private boolean hasInstallationGuide;
    private boolean hasTechStack;
    private boolean hasScreenshots;
    private boolean hasFeaturesList;
    private boolean hasUsageInstructions;
    private boolean hasApiDocumentation;
    private boolean hasContributionGuidelines;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "readme_missing_sections", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "missing_section")
    private List<String> missingSections = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "readme_suggestions", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "suggestion", length = 500)
    private List<String> improvementSuggestions = new ArrayList<>();

    // Safe AI-Generated Markdown Draft (Never auto-pushed without approval)
    @Column(columnDefinition = "TEXT")
    private String generatedImprovedDraft;

    @Column(length = 500)
    private String safetyNotice;

    private String analyzedAt;

    public List<String> getMissingSections() {
        return missingSections != null ? new ArrayList<>(missingSections) : new ArrayList<>();
    }

    public List<String> getImprovementSuggestions() {
        return improvementSuggestions != null ? new ArrayList<>(improvementSuggestions) : new ArrayList<>();
    }
}
