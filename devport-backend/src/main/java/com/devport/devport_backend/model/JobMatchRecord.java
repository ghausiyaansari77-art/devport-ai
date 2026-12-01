package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "job_match_records")
public class JobMatchRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    private String jobTitle;
    private String companyName;

    @Column(length = 500)
    private String jobDescriptionSnippet;

    private int overallMatchScore;

    @Column(length = 1000)
    private String skillGapSummary;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_matching_skills", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "skill")
    private List<String> matchingSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_missing_skills", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "skill")
    private List<String> missingSkills = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_recommended_projects", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "project", length = 500)
    private List<String> recommendedProjects = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "job_resume_tips", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "tip", length = 500)
    private List<String> resumeOptimizationTips = new ArrayList<>();

    private String evaluatedAt;
}
