package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.RecruiterEvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recruiter/evaluate")
@CrossOrigin(origins = "*")
@Tag(name = "Module 3: Recruiter Intelligence Platform", description = "Features 25 & 26: Configurable Candidate Match Score & Side-by-Side Comparison APIs")
public class RecruiterEvaluationController {

    @Autowired
    private RecruiterEvaluationService evaluationService;

    @Operation(summary = "Compute Configurable & Explainable Candidate Match Score")
    @PostMapping("/match-score")
    public ResponseEntity<?> computeMatchScore(@RequestBody Map<String, Object> body) {
        try {
            String username = (String) body.getOrDefault("githubUsername", "");
            if (username.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "GitHub username is required."));
            }
            String role = (String) body.getOrDefault("jobRole", "Full Stack Developer");
            String skillsCsv = (String) body.getOrDefault("requiredSkills", "");

            int wSkill = body.get("skillWeight") instanceof Number ? ((Number) body.get("skillWeight")).intValue() : 40;
            int wProj = body.get("projectWeight") instanceof Number ? ((Number) body.get("projectWeight")).intValue() : 25;
            int wEvid = body.get("evidenceWeight") instanceof Number ? ((Number) body.get("evidenceWeight")).intValue() : 20;
            int wDoc = body.get("docWeight") instanceof Number ? ((Number) body.get("docWeight")).intValue() : 15;

            return ResponseEntity.ok(evaluationService.evaluateConfigurableCandidateMatch(
                    username.trim(), role, skillsCsv, wSkill, wProj, wEvid, wDoc
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Match score computation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Compare Multiple Candidates Side-by-Side on Job-Related Evidence")
    @PostMapping("/compare")
    public ResponseEntity<?> compareCandidates(@RequestBody Map<String, Object> body) {
        try {
            List<String> usernames = (List<String>) body.getOrDefault("usernames", List.of());
            if (usernames.size() < 2) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please provide at least 2 candidate usernames to compare."));
            }
            String focusSkills = (String) body.getOrDefault("focusSkills", "JavaScript, React, Java, Spring Boot");
            return ResponseEntity.ok(evaluationService.compareCandidatesSideBySide(usernames, focusSkills));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Candidate comparison failed: " + e.getMessage()));
        }
    }
}
