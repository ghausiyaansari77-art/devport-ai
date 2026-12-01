package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "repository_quality_reports", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"githubUsername", "repoName"})
})
public class RepositoryQualityReport implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    @Column(nullable = false)
    private String repoName;

    private int overallQualityScore; // 0 to 100

    // 8 Engineering Quality Ratings (e.g., "Good", "Average", "Poor", "Needs Review")
    private String codeStructureRating;
    private String documentationRating;
    private String maintainabilityRating;
    private String testingRating;
    private String dependenciesRating;
    private String errorHandlingRating;
    private String securityRating;
    private String configurationRating;

    // Detailed Evidence-Backed Findings
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "quality_findings", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "finding", length = 600)
    private List<String> qualityObservations = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "quality_remediations", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "remediation", length = 600)
    private List<String> remediationSteps = new ArrayList<>();

    @Column(length = 500)
    private String securityDisclaimer;

    private String auditedAt;

    public List<String> getQualityObservations() {
        return qualityObservations != null ? new ArrayList<>(qualityObservations) : new ArrayList<>();
    }

    public List<String> getRemediationSteps() {
        return remediationSteps != null ? new ArrayList<>(remediationSteps) : new ArrayList<>();
    }
}
