package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.CareerCapstoneService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/capstone")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Features 18, 19 & 20: Project Recommendations, Progress Tracker & AI Career Coach APIs")
public class CareerCapstoneController {

    @Autowired
    private CareerCapstoneService capstoneService;

    // FEATURE 18: AI Project Recommendations
    @Operation(summary = "Recommend Tailored Portfolio Projects")
    @PostMapping("/projects/recommend/{username}")
    public ResponseEntity<?> recommendProjects(
            @PathVariable String username,
            @RequestParam(defaultValue = "Full Stack & System Engineering") String focus) {
        try {
            return ResponseEntity.ok(capstoneService.recommendPortfolioProjects(username.trim(), focus));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Project recommendation failed: " + e.getMessage()));
        }
    }

    // FEATURE 19: Developer Progress Tracker
    @Operation(summary = "Get Live Cross-Module Developer Progress Dashboard")
    @GetMapping("/progress/{username}")
    public ResponseEntity<?> getProgress(@PathVariable String username) {
        try {
            return ResponseEntity.ok(capstoneService.getDeveloperProgressDashboard(username.trim()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to load progress dashboard: " + e.getMessage()));
        }
    }

    @Operation(summary = "Add Project to Progress Tracker")
    @PostMapping("/progress/{username}/project")
    public ResponseEntity<?> addProject(@PathVariable String username, @RequestBody Map<String, String> body) {
        String title = body.getOrDefault("title", "Portfolio Project");
        String tech = body.getOrDefault("techStack", "Full Stack");
        return ResponseEntity.ok(capstoneService.addTrackedProject(username.trim(), title, tech));
    }

    @Operation(summary = "Toggle Project Completion Status")
    @PostMapping("/progress/{username}/project/{index}/toggle")
    public ResponseEntity<?> toggleProject(@PathVariable String username, @PathVariable int index) {
        return ResponseEntity.ok(capstoneService.toggleProjectStatus(username.trim(), index));
    }

    @Operation(summary = "Log New Career Milestone")
    @PostMapping("/progress/{username}/milestone")
    public ResponseEntity<?> addMilestone(@PathVariable String username, @RequestBody Map<String, String> body) {
        String milestone = body.getOrDefault("milestone", "");
        if (milestone.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Milestone text cannot be empty."));
        }
        return ResponseEntity.ok(capstoneService.addCareerMilestone(username.trim(), milestone));
    }

    // FEATURE 20: Context-Aware AI Career Coach
    @Operation(summary = "Ask Context-Aware AI Career Coach")
    @PostMapping("/coach/{username}")
    public ResponseEntity<?> askCoach(@PathVariable String username, @RequestBody Map<String, String> body) {
        try {
            String question = body.getOrDefault("question", "");
            if (question.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please enter a career question."));
            }
            return ResponseEntity.ok(capstoneService.askCareerCoach(username.trim(), question));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "AI Career Coach error: " + e.getMessage()));
        }
    }
}