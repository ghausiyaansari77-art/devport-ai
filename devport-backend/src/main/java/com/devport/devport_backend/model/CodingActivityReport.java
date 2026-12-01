package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "coding_activity_reports")
public class CodingActivityReport implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private int totalPublicRepositories;
    private int activeRepositoriesCount;     // Updated within last 90 days
    private int recentCommitsCount;          // Commits in recent public events window
    private String lastActivityRelative;     // e.g., "2 days ago"
    private String mostActiveRepository;     // Repo with highest recent commits/updates
    private String commitFrequencySummary;   // e.g., "High Consistency (14.2 commits/week)"
    private String repoUpdateFrequency;      // e.g., "5 repos updated in last 90 days"

    @Column(length = 500)
    private String scopeDisclaimer;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "activity_weekly_points", joinColumns = @JoinColumn(name = "report_id"))
    private List<WeeklyActivityPoint> weeklyActivity = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "activity_monthly_points", joinColumns = @JoinColumn(name = "report_id"))
    private List<MonthlyActivityPoint> monthlyTrends = new ArrayList<>();

    private String analyzedAt;

    public List<WeeklyActivityPoint> getWeeklyActivity() {
        return weeklyActivity != null ? new ArrayList<>(weeklyActivity) : new ArrayList<>();
    }

    public List<MonthlyActivityPoint> getMonthlyTrends() {
        return monthlyTrends != null ? new ArrayList<>(monthlyTrends) : new ArrayList<>();
    }
}
