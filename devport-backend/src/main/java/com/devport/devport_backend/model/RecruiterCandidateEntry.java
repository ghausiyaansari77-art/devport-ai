package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "recruiter_candidates", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"recruiterEmail", "githubUsername"})
})
public class RecruiterCandidateEntry implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recruiterEmail;

    @Column(nullable = false)
    private String githubUsername;

    private String candidateName;
    private String primaryLanguages;
    private int healthScore;

    private boolean saved;
    private boolean shortlisted;

    // Feature 27: Shortlist Category & Pipeline Status
    private String shortlistCategory; // e.g., "Frontend", "Backend", "Full Stack", "Systems"
    private String shortlistStatus;   // e.g., "Under Review", "Technical Interview", "Final Round", "Offer Ready"

    // Feature 28: Saved Candidate Collections
    private String collectionName;    // e.g., "Frontend Developers", "Java Backend Pool", "General Talent"

    @Column(length = 1000)
    private String recruiterNotes;

    private String lastViewedAt;
}
