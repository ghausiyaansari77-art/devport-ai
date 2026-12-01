package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "developer_portfolio_sites")
public class DeveloperPortfolioSite implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String githubUsername;

    // Feature 34: Public Visibility, Custom Slug & SEO Metadata
    @Column(unique = true)
    private String customSlug;      
       private Boolean publicVisible = true;  // true = Public, false = Private

    private String seoTitle;
    @Column(length = 500)
    private String seoDescription;

    // Feature 32 & 33: Theme, Layout & Custom Profile Info
    private String selectedTheme;
    private String customAccentHex;
    private String profileLayout;    // "classic-split", "centered-hero", "compact-banner"

    private String customDisplayName;
    private String heroTagline;
    @Column(length = 2000)
    private String customBio;

    // Featured Repositories & Ordered Visible Sections
    @Column(length = 1000)
    private String featuredReposCsv; // e.g., "linux,uemacs,AudioNoise"

    private String sectionOrderCsv;  // e.g., "bio,skills,languages,projects,resume,contact"
    private String hiddenSectionsCsv;// e.g., "languages"

    // Contact & Social Links
    private String contactEmail;
    private String linkedinUrl;
    private String twitterUrl;
    private String websiteUrl;

    private String updatedAt;
}
