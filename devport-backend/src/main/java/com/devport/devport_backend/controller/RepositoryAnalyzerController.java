package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.RepositoryAnalysis;
import com.devport.devport_backend.service.RepositoryAnalyzerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/repos")
@CrossOrigin(origins = "*")
@Tag(name = "Module 1: Developer Intelligence Engine", description = "Feature 2: Evidence-Based Repository Analyzer APIs")
public class RepositoryAnalyzerController {

    @Autowired
    private RepositoryAnalyzerService repoAnalyzerService;

    @Operation(summary = "List Developer Repositories", description = "Fetches all public non-forked repositories for a GitHub username.")
    @GetMapping("/list/{username}")
    public ResponseEntity<?> listRepositories(@PathVariable String username) {
        try {
            List<Map<String, Object>> repos = repoAnalyzerService.getUserRepositories(username.trim());
            return ResponseEntity.ok(repos);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Failed to fetch repositories: " + e.getMessage()));
        }
    }

    @Operation(summary = "Deep Analyze Repository", description = "Scans file tree, README, and dependency config files to generate a grounded AI architectural report.")
    @PostMapping("/analyze/{username}/{repoName}")
    public ResponseEntity<?> analyzeRepository(@PathVariable String username, @PathVariable String repoName) {
        try {
            RepositoryAnalysis analysis = repoAnalyzerService.analyzeRepository(username.trim(), repoName.trim());
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Repository analysis failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Repository Analysis", description = "Evicts Redis cache and re-runs deep analysis on the repository.")
    @PostMapping("/refresh/{username}/{repoName}")
    public ResponseEntity<?> refreshRepository(@PathVariable String username, @PathVariable String repoName) {
        try {
            RepositoryAnalysis analysis = repoAnalyzerService.refreshRepositoryAnalysis(username.trim(), repoName.trim());
            return ResponseEntity.ok(analysis);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Repository refresh failed: " + e.getMessage()));
        }
    }
}