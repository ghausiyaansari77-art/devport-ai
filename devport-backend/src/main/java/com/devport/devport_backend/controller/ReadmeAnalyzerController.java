package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.ReadmeAnalysisReport;
import com.devport.devport_backend.service.ReadmeAnalyzerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/readme")
@CrossOrigin(origins = "*")
@Tag(name = "Developer Intelligence Engine", description = "Feature 8: README Analyzer & Safe Draft Generator APIs")
public class ReadmeAnalyzerController {

    @Autowired
    private ReadmeAnalyzerService readmeService;

    @Operation(summary = "Analyze Repository README & Generate Draft")
    @PostMapping("/analyze/{username}/{repoName}")
    public ResponseEntity<?> analyzeReadme(@PathVariable String username, @PathVariable String repoName) {
        try {
            ReadmeAnalysisReport report = readmeService.analyzeReadme(username.trim(), repoName.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "README analysis failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh README Analysis")
    @PostMapping("/refresh/{username}/{repoName}")
    public ResponseEntity<?> refreshReadme(@PathVariable String username, @PathVariable String repoName) {
        try {
            ReadmeAnalysisReport report = readmeService.refreshReadmeAnalysis(username.trim(), repoName.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "README refresh failed: " + e.getMessage()));
        }
    }
}
