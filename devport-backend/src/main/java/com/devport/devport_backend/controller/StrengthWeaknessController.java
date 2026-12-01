package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.StrengthWeaknessReport;
import com.devport.devport_backend.service.StrengthWeaknessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/insights")
@CrossOrigin(origins = "*")
@Tag(name = "Developer Intelligence Engine", description = "Feature 9: Developer Strength & Weakness Analyzer APIs")
public class StrengthWeaknessController {

    @Autowired
    private StrengthWeaknessService strengthWeaknessService;

    @Operation(summary = "Analyze Developer Strengths & Weaknesses")
    @GetMapping("/analyze/{username}")
    public ResponseEntity<?> analyzeInsights(@PathVariable String username) {
        try {
            StrengthWeaknessReport report = strengthWeaknessService.analyzeStrengthsAndWeaknesses(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Strength & Weakness analysis failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Developer Strengths & Weaknesses")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshInsights(@PathVariable String username) {
        try {
            StrengthWeaknessReport report = strengthWeaknessService.refreshStrengthsAndWeaknesses(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Insights refresh failed: " + e.getMessage()));
        }
    }
}
