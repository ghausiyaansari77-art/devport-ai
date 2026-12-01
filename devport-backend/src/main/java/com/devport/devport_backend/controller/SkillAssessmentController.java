package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.SkillAssessment;
import com.devport.devport_backend.service.SkillAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/skills")
@CrossOrigin(origins = "*")
@Tag(name = "Module 1: Developer Intelligence Engine", description = "Feature 3: AI Skill Assessment Engine APIs")
public class SkillAssessmentController {

    @Autowired
    private SkillAssessmentService skillAssessmentService;

    @Operation(summary = "Assess Developer Skills", description = "Evaluates repositories, dependencies, and architecture to produce categorized, evidence-based skill estimates.")
    @PostMapping("/assess/{username}")
    public ResponseEntity<?> assessSkills(@PathVariable String username) {
        try {
            SkillAssessment assessment = skillAssessmentService.assessDeveloperSkills(username.trim());
            return ResponseEntity.ok(assessment);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Skill assessment failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Skill Assessment", description = "Clears Redis cache and re-evaluates developer skills across live repositories.")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshSkills(@PathVariable String username) {
        try {
            SkillAssessment assessment = skillAssessmentService.refreshSkillAssessment(username.trim());
            return ResponseEntity.ok(assessment);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Skill refresh failed: " + e.getMessage()));
        }
    }
}
