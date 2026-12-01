package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "language_analytics")
public class LanguageAnalytics implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private String mostUsedLanguage;
    private double mostUsedPercentage;
    private int totalRepositoriesScanned;

    @Column(length = 500)
    private String codeVolumeDisclaimer;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "language_stat_items", joinColumns = @JoinColumn(name = "analytics_id"))
    private List<LanguageStatItem> languageStats = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "language_timeline_points", joinColumns = @JoinColumn(name = "analytics_id"))
    private List<LanguageTimelinePoint> timeline = new ArrayList<>();

    private String analyzedAt;

    public List<LanguageStatItem> getLanguageStats() {
        return languageStats != null ? new ArrayList<>(languageStats) : new ArrayList<>();
    }

    public List<LanguageTimelinePoint> getTimeline() {
        return timeline != null ? new ArrayList<>(timeline) : new ArrayList<>();
    }
}
