package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.CodingActivityReport;
import com.devport.devport_backend.service.CodingActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/activity")
@CrossOrigin(origins = "*")
@Tag(name = "Developer Intelligence Engine", description = "Feature 6: Coding Activity & Contribution Trends APIs")
public class CodingActivityController {

    @Autowired
    private CodingActivityService activityService;

    @Operation(summary = "Analyze Coding Activity", description = "Tracks recent commits, weekly distribution, active repositories, and monthly trends.")
    @GetMapping("/analyze/{username}")
    public ResponseEntity<?> analyzeActivity(@PathVariable String username) {
        try {
            CodingActivityReport report = activityService.analyzeCodingActivity(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Coding activity analysis failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Refresh Coding Activity", description = "Evicts Redis cache and fetches fresh public activity metrics.")
    @PostMapping("/refresh/{username}")
    public ResponseEntity<?> refreshActivity(@PathVariable String username) {
        try {
            CodingActivityReport report = activityService.refreshCodingActivity(username.trim());
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Coding activity refresh failed: " + e.getMessage()));
        }
    }
}

