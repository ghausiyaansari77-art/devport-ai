package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "portfolio_recruiter_inquiries")
public class RecruiterInquiryMessage implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String targetGithubUsername;

    private String senderName;
    private String senderEmail;
    private String companyOrOrg;
    private String opportunityType; // "Full-Time Role", "Internship", "Freelance Project", "Collaboration"

    @Column(length = 1500)
    private String messageBody;

    private String status; // "NEW", "READ", "REPLIED"
    private String sentAt;
}
