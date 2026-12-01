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
public class WeeklyActivityPoint implements Serializable {
    private String dayLabel;     // Mon, Tue, Wed, Thu, Fri, Sat, Sun
    private int commitCount;     // Total commits pushed on this day
}

