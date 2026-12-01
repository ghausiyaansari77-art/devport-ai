package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "saas_plan_usage_records")
public class SaaSPlanAndUsageRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Feature 41: GitHub Sync Scheduler
    private boolean autoSyncEnabled;
    private String syncFrequency; // "EVERY_6_HOURS", "DAILY", "WEEKLY"
    private String lastSyncedAt;
    private String nextScheduledSync;

    // Feature 45: Subscription & Billing Plan
    private String planTier;      // "FREE_STARTER", "PRO_ENGINEER", "TEAM_RECRUITER"
    private String billingStatus; // "ACTIVE", "TRIALING"
    private double monthlyPriceUsd;
    private String renewalDate;

    // Feature 46: AI Usage & Cost Telemetry
    private long aiRequestsCount;
    private long estimatedTokensUsed;
    private double estimatedAiCostUsd;
}
