package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "portfolio_branding_assets")
public class PortfolioBrandingAssets implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Feature 37: Managed Featured Repos (Format: "repoName :: pinned(true/false) :: hidden(true/false)")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_managed_repos", joinColumns = @JoinColumn(name = "asset_id"))
    @Column(name = "repo_entry", length = 500)
    private List<String> managedRepoEntries = new ArrayList<>();

    // Feature 38: Social & Coding Profiles (Format: "platform :: customLabel :: url :: visible(true/false)")
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "portfolio_social_links", joinColumns = @JoinColumn(name = "asset_id"))
    @Column(name = "social_entry", length = 600)
    private List<String> socialLinkEntries = new ArrayList<>();

    private String updatedAt;

    public List<String> getManagedRepoEntries() {
        return managedRepoEntries != null ? new ArrayList<>(managedRepoEntries) : new ArrayList<>();
    }

    public List<String> getSocialLinkEntries() {
        return socialLinkEntries != null ? new ArrayList<>(socialLinkEntries) : new ArrayList<>();
    }
}
