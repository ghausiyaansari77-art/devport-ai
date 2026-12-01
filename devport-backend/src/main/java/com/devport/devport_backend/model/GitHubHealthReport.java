package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "github_health_reports")
public class GitHubHealthReport implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private int overallHealthScore;          // Composite 0-100 score
    private int profileCompletenessScore;    // Pillar 1 (0-100)
    private int repositoryDocumentationScore;// Pillar 2 (0-100)
    private int projectOrganizationScore;    // Pillar 3 (0-100)
    private int developmentActivityScore;    // Pillar 4 (0-100)

    private String healthTier;               // e.g., "Recruiter-Ready Elite", "Strong Foundation", "Needs Optimization"

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "health_score_insights", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "insight", length = 500)
    private List<String> pillarBreakdownNotes = new ArrayList<>();

    @Column(length = 500)
    private String separationDisclaimer;

    private String evaluatedAt;

    public List<String> getPillarBreakdownNotes() {
        return pillarBreakdownNotes != null ? new ArrayList<>(pillarBreakdownNotes) : new ArrayList<>();
    }
}
