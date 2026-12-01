package com.devport.devport_backend.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class LanguageTimelinePoint implements Serializable {
    private String year;                 // e.g., "2024", "2025", "2026"
    private int repositoriesCreated;     // Total repos created in that year
    private String primaryLanguage;      // Most active language in that year
    private String breakdownSummary;     // e.g., "Java (2 repos), JavaScript (3 repos)"
}

