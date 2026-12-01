package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "portfolio_analytics_records")
public class PortfolioAnalyticsRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private long totalViews;
    private long uniqueVisitors;
    private long resumeDownloads;

    // Stores anonymized visitor hashes (never raw IPs) for privacy-safe unique counts
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_anon_visitors", joinColumns = @JoinColumn(name = "analytics_id"))
    @Column(name = "visitor_hash")
    private List<String> anonymizedVisitorHashes = new ArrayList<>();

    // Format: "ProjectName :: ClickCount"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_project_clicks", joinColumns = @JoinColumn(name = "analytics_id"))
    @Column(name = "project_click_entry")
    private List<String> projectClickEntries = new ArrayList<>();

    // Format: "ReferralSource :: Count" (e.g., "LinkedIn :: 14", "GitHub :: 9", "Direct :: 22")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_referral_sources", joinColumns = @JoinColumn(name = "analytics_id"))
    @Column(name = "referral_entry")
    private List<String> referralEntries = new ArrayList<>();

    // Format: "YYYY-MM-DD :: ViewsCount"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_daily_trends", joinColumns = @JoinColumn(name = "analytics_id"))
    @Column(name = "daily_entry")
    private List<String> dailyTrendEntries = new ArrayList<>();

    private String updatedAt;

    public List<String> getAnonymizedVisitorHashes() {
        return anonymizedVisitorHashes != null ? new ArrayList<>(anonymizedVisitorHashes) : new ArrayList<>();
    }

    public List<String> getProjectClickEntries() {
        return projectClickEntries != null ? new ArrayList<>(projectClickEntries) : new ArrayList<>();
    }

    public List<String> getReferralEntries() {
        return referralEntries != null ? new ArrayList<>(referralEntries) : new ArrayList<>();
    }

    public List<String> getDailyTrendEntries() {
        return dailyTrendEntries != null ? new ArrayList<>(dailyTrendEntries) : new ArrayList<>();
    }
}
