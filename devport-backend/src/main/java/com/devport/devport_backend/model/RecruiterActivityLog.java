package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "recruiter_activity_logs")
public class RecruiterActivityLog implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recruiterEmail;

    private String actionType;      // e.g., "CANDIDATE_VIEWED", "SHORTLISTED", "NOTES_UPDATED", "JOB_MATCHING_COMPLETED"
    private String targetSubject;   // e.g., "@torvalds" or "Backend Developer"

    @Column(length = 600)
    private String details;

    private String timestamp;
}

