package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "recruiter_accounts")
public class RecruiterAccount implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    private String fullName;
    private String companyName;
    private String designation;
    private String role; // "RECRUITER" or "ADMIN"

    private boolean emailVerified;
    private String verificationCode;
    private String resetToken;
    private String activeSessionToken;

    private String createdAt;
}

