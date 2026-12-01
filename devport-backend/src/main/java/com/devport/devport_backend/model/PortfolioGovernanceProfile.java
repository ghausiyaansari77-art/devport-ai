package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "portfolio_governance_profiles")
public class PortfolioGovernanceProfile implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Feature 39: Availability & Contact Privacy Controls
    private String availabilityStatus; // "Open to Opportunities", "Available for Internships", "Available for Freelance", "Not Currently Available"
    private Boolean showPublicEmail = true;
    private Boolean allowContactForm = true;
    private Boolean allowResumeDownload = true;

    private String publicEmail;
    private String linkedinUrl;

    // Feature 40: SEO & Indexing Controls
    private String seoTitle;
    @Column(length = 500)
    private String seoDescription;
    private String ogPreviewImageUrl;
    private Boolean allowSearchIndexing = true; // true = index,follow | false = noindex,nofollow

    private String updatedAt;
}

