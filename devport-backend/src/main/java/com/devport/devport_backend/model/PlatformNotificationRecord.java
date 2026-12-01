package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "platform_notifications")
public class PlatformNotificationRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    private String category; // "AI_AUDIT", "RECRUITER_INQUIRY", "SYNC_SCHEDULER", "BILLING"
    private String title;
    private String message;
    private boolean readFlag;
    private String createdAt;
}

