package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "developer_resumes")
public class DeveloperResume implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private String selectedTemplate; // "modern", "ats", "architect"
    private String sectionOrderCsv;  // e.g., "summary,skills,projects,experience,education,certifications,achievements"

    // 1. Personal Information, GitHub & Portfolio
    private String fullName;
    private String email;
    private String phone;
    private String location;
    private String githubUrl;
    private String portfolioUrl;

    // 2. Professional Summary
    @Column(length = 2000)
    private String professionalSummary;

    // 3. Technical Skills (Comma-separated or categorized text)
    @Column(length = 2000)
    private String technicalSkills;

    // 4. Projects (Seeded from verified GitHub repos, user editable)
    @Column(columnDefinition = "TEXT")
    private String projectsContent;

    // 5. Work Experience (Strictly user-provided, never assumed)
    @Column(columnDefinition = "TEXT")
    private String workExperience;

    // 6. Education (Strictly user-provided, never assumed)
    @Column(columnDefinition = "TEXT")
    private String education;

    // 7. Certifications (Strictly user-provided)
    @Column(columnDefinition = "TEXT")
    private String certifications;

    // 8. Achievements (Strictly user-provided)
    @Column(columnDefinition = "TEXT")
    private String achievements;

    @Column(length = 500)
    private String dataIntegrityNote;

    private String updatedAt;
}
