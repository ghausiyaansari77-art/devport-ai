package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "strength_weakness_reports")
public class StrengthWeaknessReport implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    @Column(length = 1000)
    private String executiveSummary;

    private String primaryDeveloperArchetype; // e.g., "Full-Stack Product Builder", "Backend Systems Engineer"

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "developer_strengths", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "strength", length = 500)
    private List<String> strengths = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "developer_weaknesses", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "weakness", length = 500)
    private List<String> improvementAreas = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "developer_action_plan", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "action_step", length = 500)
    private List<String> personalizedActionPlan = new ArrayList<>();

    private String analyzedAt;

    public List<String> getStrengths() {
        return strengths != null ? new ArrayList<>(strengths) : new ArrayList<>();
    }

    public List<String> getImprovementAreas() {
        return improvementAreas != null ? new ArrayList<>(improvementAreas) : new ArrayList<>();
    }

    public List<String> getPersonalizedActionPlan() {
        return personalizedActionPlan != null ? new ArrayList<>(personalizedActionPlan) : new ArrayList<>();
    }
}
