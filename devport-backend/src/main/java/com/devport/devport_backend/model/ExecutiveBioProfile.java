package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "executive_bio_profiles")
public class ExecutiveBioProfile implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private String targetRole;      // Software Engineer, Frontend, Backend, Full Stack, Java, Python, React
    private String selectedTone;    // Executive, Technical, Recruiter-Optimized, Confident

    @Column(length = 1000)
    private String shortBio;        // 2-3 lines professional introduction

    @Column(length = 2000)
    private String professionalBio; // Detailed developer introduction

    @Column(length = 2000)
    private String recruiterBio;    // Recruiter-focused summary

    @Column(columnDefinition = "TEXT")
    private String linkedinSummary; // LinkedIn About section content

    @Column(length = 500)
    private String evidenceGroundingNote;

    private String updatedAt;
}

