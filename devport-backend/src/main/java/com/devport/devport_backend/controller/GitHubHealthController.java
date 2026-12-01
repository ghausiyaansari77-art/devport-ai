package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.GitHubHealthReport;
import com.devport.devport_backend.service.GitHubHealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@CrossOrigin(origins = "*")
@Tag(name = "Developer Intelligence Engine", description = "Feature 10: 4-Pillar GitHub Health Score APIs")
public class GitHubHealthController {

    @Autowired
    private GitHubHealthService healthService;

    @Operation(summary = "Evaluate 4-Pillar GitHub Health Score")
    @GetMapping("/evaluate/{username}")
    public ResponseEntity<?> evaluateHealth(@PathVariable String username) {
        try {
            GitHubHealthReport report = healthService.evaluateGitHubHealth(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "GitHub health evaluation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh 4-Pillar GitHub Health Score")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshHealth(@PathVariable String username) {
        try {
            GitHubHealthReport report = healthService.refreshGitHubHealth(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "GitHub health refresh failed: " + e.getMessage()));
        }
    }
}
