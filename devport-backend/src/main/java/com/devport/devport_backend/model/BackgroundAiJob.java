package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "background_ai_jobs")
public class BackgroundAiJob implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String jobUuid;

    private String githubUsername;
    private String jobType;        // "FULL_AI_AUDIT", "PORTFOLIO_BENCHMARK"
    private String status;         // "QUEUED", "PROCESSING", "COMPLETED", "FAILED"
    private int progressPercent;

    // Point 6: AI Reliability, Confidence, Hallucination & User Approval Governance
    private int confidenceScore;
    private String hallucinationCheckStatus; // "VERIFIED_GROUNDED", "FLAGGED_REVIEW"
    private boolean promptInjectionDetected;
    private String approvalStatus;           // "PENDING_USER_APPROVAL", "APPROVED_BY_USER"

    @Column(length = 3000)
    private String structuredJsonResult;

    private String createdAt;
    private String completedAt;
}
