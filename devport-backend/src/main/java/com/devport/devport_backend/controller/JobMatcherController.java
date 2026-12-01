package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.JobMatchRecord;
import com.devport.devport_backend.service.JobMatcherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/jobs")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Feature 16: Holistic Job Description Matcher & Match History APIs")
public class JobMatcherController {

    @Autowired
    private JobMatcherService jobMatcherService;

    @Operation(summary = "Evaluate & Save Job Match Report")
    @PostMapping("/evaluate/{username}")
    public ResponseEntity<?> evaluateJob(@PathVariable String username, @RequestBody Map<String, String> payload) {
        try {
            String jobTitle = payload.getOrDefault("jobTitle", "Software Engineer");
            String companyName = payload.getOrDefault("companyName", "Target Company");
            String jobDescription = payload.getOrDefault("jobDescription", "");

            if (jobDescription.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Job description cannot be empty."));
            }

            JobMatchRecord saved = jobMatcherService.evaluateAndSaveJobMatch(
                    username.trim(), jobTitle, companyName, jobDescription
            );
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Job matching failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Get Saved Job Match History")
    @GetMapping("/history/{username}")
    public ResponseEntity<List<JobMatchRecord>> getJobHistory(@PathVariable String username) {
        return ResponseEntity.ok(jobMatcherService.getSavedJobHistory(username.trim()));
    }

    @Operation(summary = "Delete Saved Job Record")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteJob(@PathVariable Long id) {
        jobMatcherService.deleteJobRecord(id);
        return ResponseEntity.ok(Map.of("deleted", true));
    }
}
