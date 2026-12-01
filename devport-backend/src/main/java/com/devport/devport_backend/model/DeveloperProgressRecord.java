package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "developer_progress_records")
public class DeveloperProgressRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Format: "Project Title :: Status (In Progress / Completed) :: Tech Stack"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "progress_tracked_projects", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "project_entry", length = 600)
    private List<String> trackedProjects = new ArrayList<>();

    // Format: "Milestone Title :: Date/Month"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "progress_career_milestones", joinColumns = @JoinColumn(name = "record_id"))
    @Column(name = "milestone_entry", length = 500)
    private List<String> careerMilestones = new ArrayList<>();

    private String updatedAt;

    public List<String> getTrackedProjects() {
        return trackedProjects != null ? new ArrayList<>(trackedProjects) : new ArrayList<>();
    }

    public List<String> getCareerMilestones() {
        return careerMilestones != null ? new ArrayList<>(careerMilestones) : new ArrayList<>();
    }
}

