package com.devport.devport_backend.model;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;

@Data
@Entity
@Table(name = "stored_repositories")
public class StoredRepositoryRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String githubUsername;

    @Column(nullable = false)
    private String repoName;

    private String primaryLanguage;
    private int starsCount;
    private int forksCount;
    private String repoUrl;
    private String syncedAt;
}
