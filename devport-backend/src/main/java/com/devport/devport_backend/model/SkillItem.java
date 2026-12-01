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
public class SkillItem implements Serializable {
    private String skillName;
    private String category;
    private int estimatedScore;
    private String proficiencyLevel;
    private Integer previousScore;
    private Integer scoreDelta;
    private String confidenceLevel;
    private String evidenceSource;
}
