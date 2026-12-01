package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "candidate_discovery_profiles")
public class CandidateDiscoveryProfile implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Explicit Opt-In Privacy & Consent Controls
    private boolean openToRecruiters;
    private boolean shareLocationConsent;

    private String fullName;
    private String developerRole;      // e.g., "Full Stack Developer", "Backend Engineer"
    private String experienceLevel;    // e.g., "Fresher / 0-1 Yrs", "1-3 Yrs", "3-5 Yrs", "Senior 5+ Yrs"
    private String primaryLanguagesCsv;// e.g., "Java, JavaScript, C"
    private String technicalSkillsCsv; // e.g., "Spring Boot, React, PostgreSQL, Redis"
    private String voluntaryLocation;  // Only populated if shareLocationConsent == true
    private int publicRepoCount;
    private String portfolioUrl;
    private boolean hasPortfolio;

    @Column(length = 1000)
    private String profileSummary;

    private String optedInAt;
}
