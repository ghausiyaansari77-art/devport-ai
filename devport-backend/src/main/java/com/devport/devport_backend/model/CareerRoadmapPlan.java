package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "career_roadmap_plans")
public class CareerRoadmapPlan implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private String targetCareerRole; // e.g., "Full Stack Developer", "Backend Engineer"
    private String currentSkillsSummary;

    // Structured phases stored as formatted strings: "Phase Title :: Topic1, Topic2, Topic3 :: Recommended Project :: Resource Link"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "roadmap_phases", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "phase_entry", length = 1200)
    private List<String> phases = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "roadmap_weekly_goals", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "goal", length = 500)
    private List<String> weeklyLearningGoals = new ArrayList<>();

    // Interactive Completed Topics Checklist persisted in PostgreSQL
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "roadmap_completed_topics", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "completed_topic")
    private List<String> completedTopics = new ArrayList<>();

    private String updatedAt;

    public List<String> getPhases() {
        return phases != null ? new ArrayList<>(phases) : new ArrayList<>();
    }

    public List<String> getWeeklyLearningGoals() {
        return weeklyLearningGoals != null ? new ArrayList<>(weeklyLearningGoals) : new ArrayList<>();
    }

    public List<String> getCompletedTopics() {
        return completedTopics != null ? new ArrayList<>(completedTopics) : new ArrayList<>();
    }
}
