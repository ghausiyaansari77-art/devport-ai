package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.*;

@Data
@Entity
@Table(name = "skill_assessments")
public class SkillAssessment implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private int repositoriesScannedCount;
    private int assessmentRunCount = 1; // Tracks how many times assessed for historical comparison

    @Column(length = 1000)
    private String overallEngineeringSummary;

    @Column(length = 500)
    private String assessmentDisclaimer;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "assessed_skill_items", joinColumns = @JoinColumn(name = "assessment_id"))
    private List<SkillItem> skills = new ArrayList<>();

    // Current 7-Axis Radar Category Scores
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "radar_current_scores", joinColumns = @JoinColumn(name = "assessment_id"))
    @MapKeyColumn(name = "category_name")
    @Column(name = "score")
    private Map<String, Integer> radarCategoryScores = new LinkedHashMap<>();

    // Previous 7-Axis Radar Category Scores (for Historical Overlay Comparison)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "radar_previous_scores", joinColumns = @JoinColumn(name = "assessment_id"))
    @MapKeyColumn(name = "category_name")
    @Column(name = "score")
    private Map<String, Integer> previousRadarScores = new LinkedHashMap<>();

    private String assessedAt;

    public List<SkillItem> getSkills() {
        return skills != null ? new ArrayList<>(skills) : new ArrayList<>();
    }

    public Map<String, Integer> getRadarCategoryScores() {
        return radarCategoryScores != null ? new LinkedHashMap<>(radarCategoryScores) : new LinkedHashMap<>();
    }

    public Map<String, Integer> getPreviousRadarScores() {
        return previousRadarScores != null ? new LinkedHashMap<>(previousRadarScores) : new LinkedHashMap<>();
    }
}
