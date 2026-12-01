package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "developer_profiles")
public class DeveloperProfile implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    private String fullName;
    private String avatarUrl;

    @Column(length = 1000)
    private String bio;

    private String location;
    private int followersCount;
    private int followingCount;
    private int publicReposCount;
    
    private String accountAge;
    private String profileUrl;

    private int profileHealthScore;
    private boolean hasProfileReadme;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profile_missing_fields", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "missing_field")
    private List<String> missingInformation = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "profile_suggestions", joinColumns = @JoinColumn(name = "profile_id"))
    @Column(name = "suggestion", length = 500)
    private List<String> improvementSuggestions = new ArrayList<>();

    private String lastAnalyzedAt;

    // FIX: Ensure standard ArrayList for Redis JSON Serialization
    public List<String> getMissingInformation() {
        return missingInformation != null ? new ArrayList<>(missingInformation) : new ArrayList<>();
    }

    public List<String> getImprovementSuggestions() {
        return improvementSuggestions != null ? new ArrayList<>(improvementSuggestions) : new ArrayList<>();
    }
}
