package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "recruiter_job_requirements")
public class RecruiterJobRequirement implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recruiterEmail;

    private String roleTitle;
    private String requiredSkillsCsv;
    private String preferredSkillsCsv;

    @Column(length = 2000)
    private String jobDescription;

    private String experienceLevel;
    private boolean active;
    private String createdAt;
}
