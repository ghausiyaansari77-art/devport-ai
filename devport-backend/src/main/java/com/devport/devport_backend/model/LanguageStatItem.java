package com.devport.devport_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class LanguageStatItem implements Serializable {
    private String languageName;      // e.g., "JavaScript", "Java"
    private double percentage;        // e.g., 38.5
    private long totalBytes;          // Actual code volume in bytes
    private int repositoryCount;      // Number of repos using this language

    @Column(length = 1000)
    private String projectNamesCsv;   // Comma-separated list of repo names
}

