package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.DeveloperProfile;
import com.devport.devport_backend.service.ProfileAnalyzerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/profile")
@CrossOrigin(origins = "*")
@Tag(name = "Module 1: Developer Intelligence Engine", description = "Feature 1: GitHub Profile Analyzer APIs")
public class ProfileAnalyzerController {

    @Autowired
    private ProfileAnalyzerService analyzerService;

    @Operation(summary = "Analyze GitHub Profile", description = "Fetches GitHub profile data, computes account age, checks Profile README, calculates Health Score (0-100), and uses Redis Cache.")
    @GetMapping("/analyze/{username}")
    public ResponseEntity<?> analyzeGitHubProfile(@PathVariable String username) {
        try {
            DeveloperProfile profile = analyzerService.analyzeProfile(username.trim());
            return ResponseEntity.ok(profile);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "GitHub profile not found or API error: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh GitHub Profile", description = "Clears Redis cache for the user and fetches fresh live data from GitHub API.")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshGitHubProfile(@PathVariable String username) {
        try {
            DeveloperProfile updatedProfile = analyzerService.refreshProfile(username.trim());
            return ResponseEntity.ok(updatedProfile);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Failed to refresh GitHub profile: " + e.getMessage()));
        }
    }
}
