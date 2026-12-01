package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.DeveloperResume;
import com.devport.devport_backend.service.ResumeBuilderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/resume")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Features 12 & 13: AI Resume Builder & Honest ATS Optimizer APIs")
public class ResumeBuilderController {

    @Autowired
    private ResumeBuilderService resumeService;

    @Operation(summary = "Get or Generate Evidence-Grounded Resume Draft")
    @GetMapping("/{username}")
    public ResponseEntity<?> getResume(
            @PathVariable String username,
            @RequestParam(defaultValue = "false") boolean regenerate) {
        try {
            DeveloperResume resume = resumeService.getOrGenerateResumeDraft(username.trim(), regenerate);
            return ResponseEntity.ok(resume);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to load resume draft: " + e.getMessage()));
        }
    }

    @Operation(summary = "Save Edited Resume & Section Ordering")
    @PutMapping("/save/{username}")
    public ResponseEntity<?> saveResume(@PathVariable String username, @RequestBody DeveloperResume payload) {
        try {
            DeveloperResume saved = resumeService.saveResume(username.trim(), payload);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to save resume: " + e.getMessage()));
        }
    }

    @Operation(summary = "Run Honest ATS Compatibility & Job Description Optimizer")
    @PostMapping("/ats-optimize/{username}")
    public ResponseEntity<?> optimizeAts(@PathVariable String username, @RequestBody Map<String, String> requestBody) {
        try {
            String jobDescription = requestBody.getOrDefault("jobDescription", "");
            if (jobDescription.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please paste a target Job Description."));
            }
            Map<String, Object> atsReport = resumeService.optimizeResumeForJobDescription(username.trim(), jobDescription);
            return ResponseEntity.ok(atsReport);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "ATS optimization failed: " + e.getMessage()));
        }
    }
}
