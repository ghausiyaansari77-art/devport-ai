package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "repository_analyses", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"githubUsername", "repoName"})
})
public class RepositoryAnalysis implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    @Column(nullable = false)
    private String repoName;

    @Column(length = 1000)
    private String description;

    private String htmlUrl;
    private String primaryLanguage;
    private int starsCount;
    private int forksCount;
    private String lastUpdated;

    // Evidence Flags & Engineering Score
    private int engineeringScore;       // 0 to 100 based on verified engineering practices
    private boolean hasReadme;
    private boolean hasTests;
    private boolean hasConfigFiles;
    private String detectedConfigFile;
    private String inspectedSourceFile; // Actual source code file read by AI

    @Column(length = 2000)
    private String aiProjectOverview;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "repo_tech_stack", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "technology")
    private List<String> technologyStack = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "repo_architecture_obs", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "observation", length = 500)
    private List<String> architectureObservations = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "repo_improvements", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "suggestion", length = 500)
    private List<String> improvementSuggestions = new ArrayList<>();

    private String analyzedAt;

    public List<String> getTechnologyStack() {
        return technologyStack != null ? new ArrayList<>(technologyStack) : new ArrayList<>();
    }

    public List<String> getArchitectureObservations() {
        return architectureObservations != null ? new ArrayList<>(architectureObservations) : new ArrayList<>();
    }

    public List<String> getImprovementSuggestions() {
        return improvementSuggestions != null ? new ArrayList<>(improvementSuggestions) : new ArrayList<>();
    }
}
