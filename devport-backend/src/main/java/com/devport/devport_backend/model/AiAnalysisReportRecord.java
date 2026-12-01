package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "ai_analysis_reports")
public class AiAnalysisReportRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    private String reportCategory; // "REPO_AUDIT", "RESUME_ATS", "INTERVIEW_EVAL"

    @Column(length = 2500)
    private String summaryPayload;

    private int scoreMetric;
    private String generatedAt;
}
