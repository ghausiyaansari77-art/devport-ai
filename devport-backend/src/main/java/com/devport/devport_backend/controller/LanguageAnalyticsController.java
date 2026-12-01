package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.LanguageAnalytics;
import com.devport.devport_backend.service.LanguageAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/languages")
@CrossOrigin(origins = "*")
@Tag(name = "Module 1: Developer Intelligence Engine", description = "Feature 5: Advanced Language Distribution & Timeline APIs")
public class LanguageAnalyticsController {

    @Autowired
    private LanguageAnalyticsService languageAnalyticsService;

    @Operation(summary = "Analyze Language Distribution", description = "Computes byte-level language percentages, repo counts, project lists, and yearly timeline.")
    @GetMapping("/analyze/{username}")
    public ResponseEntity<?> analyzeLanguages(@PathVariable String username) {
        try {
            LanguageAnalytics analytics = languageAnalyticsService.analyzeLanguageDistribution(username.trim());
            return ResponseEntity.ok(analytics);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Language analytics failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Language Distribution", description = "Evicts Redis cache and recomputes live language statistics.")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshLanguages(@PathVariable String username) {
        try {
            LanguageAnalytics analytics = languageAnalyticsService.refreshLanguageDistribution(username.trim());
            return ResponseEntity.ok(analytics);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Language refresh failed: " + e.getMessage()));
        }
    }
}
