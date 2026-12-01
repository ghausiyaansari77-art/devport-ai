package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "candidate_job_matches")
public class CandidateJobMatchRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long jobId;
    private String jobTitle;
    private String candidateGithubUsername;
    private int matchPercentage;
    private String matchedSkillsCsv;
    private String evaluatedAt;
}
