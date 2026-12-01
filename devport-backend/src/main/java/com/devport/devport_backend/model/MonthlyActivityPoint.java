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
public class MonthlyActivityPoint implements Serializable {
    private String monthLabel;   // e.g., "2026-11", "2026-10"
    private int eventsCount;     // Push/PR/Create events in that month
    private int commitCount;     // Total commits in that month
}
