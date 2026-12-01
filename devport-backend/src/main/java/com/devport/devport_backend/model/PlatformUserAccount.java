package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "platform_users")
public class PlatformUserAccount implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    private String fullName;

    @Column(unique = true)
    private String githubUsername;

    // Auth Provider: "EMAIL_PASSWORD" or "GITHUB_OAUTH"
    private String authProvider;

    private String passwordSalt;
    private String passwordHash;

    // Role-Based Access Control: "DEVELOPER", "RECRUITER", "ADMIN"
    @Column(nullable = false)
    private String role;

    private String activeSessionToken;
    private String passwordResetCode;
    private boolean accountActive;
    private String createdAt;
    private String lastLoginAt;
}
