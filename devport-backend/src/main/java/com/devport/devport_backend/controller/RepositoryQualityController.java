package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.RepositoryQualityReport;
import com.devport.devport_backend.service.RepositoryQualityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/quality")
@CrossOrigin(origins = "*")
@Tag(name = "Developer Intelligence Engine", description = "Feature 7: 8-Point Repository Engineering Quality Analyzer APIs")
public class RepositoryQualityController {

    @Autowired
    private RepositoryQualityService qualityService;

    @Operation(summary = "Evaluate Repository Engineering Quality")
    @PostMapping("/evaluate/{username}/{repoName}")
    public ResponseEntity<?> evaluateQuality(@PathVariable String username, @PathVariable String repoName) {
        try {
            RepositoryQualityReport report = qualityService.evaluateRepositoryQuality(username.trim(), repoName.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Repository quality evaluation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Repository Quality Report")
    @PostMapping("/refresh/{username}/{repoName}")
    public ResponseEntity<?> refreshQuality(@PathVariable String username, @PathVariable String repoName) {
        try {
            RepositoryQualityReport report = qualityService.refreshRepositoryQuality(username.trim(), repoName.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Repository quality refresh failed: " + e.getMessage()));
        }
    }
}
