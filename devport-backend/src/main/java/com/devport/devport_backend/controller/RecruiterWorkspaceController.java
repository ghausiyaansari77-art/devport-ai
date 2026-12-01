package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.RecruiterWorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/recruiter/workspace")
@CrossOrigin(origins = "*")
@Tag(name = "Module 3: Recruiter Intelligence Platform", description = "Features 29 & 30: Job Requirement Manager & Private Recruiter Notes / Audit History APIs")
public class RecruiterWorkspaceController {

    @Autowired
    private RecruiterWorkspaceService workspaceService;

    // FEATURE 29: Job Requirement Manager CRUD + Candidate Matching
    @Operation(summary = "List All Recruiter Job Requirements")
    @GetMapping("/jobs")
    public ResponseEntity<?> listJobs(@RequestHeader("X-Recruiter-Token") String token) {
        try {
            return ResponseEntity.ok(workspaceService.getJobs(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Create Job Requirement")
    @PostMapping("/jobs")
    public ResponseEntity<?> createJob(@RequestHeader("X-Recruiter-Token") String token, @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(workspaceService.createJob(
                    token,
                    body.getOrDefault("roleTitle", "Backend Developer"),
                    body.getOrDefault("requiredSkills", ""),
                    body.getOrDefault("preferredSkills", ""),
                    body.getOrDefault("jobDescription", ""),
                    body.getOrDefault("experienceLevel", "SDE-1 / Mid-Level")
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Edit Existing Job Requirement")
    @PutMapping("/jobs/{jobId}")
    public ResponseEntity<?> updateJob(
            @RequestHeader("X-Recruiter-Token") String token,
            @PathVariable Long jobId,
            @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(workspaceService.updateJob(
                    token,
                    jobId,
                    body.get("roleTitle"),
                    body.get("requiredSkills"),
                    body.get("preferredSkills"),
                    body.get("jobDescription"),
                    body.get("experienceLevel")
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Delete Job Requirement")
    @DeleteMapping("/jobs/{jobId}")
    public ResponseEntity<?> deleteJob(@RequestHeader("X-Recruiter-Token") String token, @PathVariable Long jobId) {
        try {
            return ResponseEntity.ok(workspaceService.deleteJob(token, jobId));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Match Candidates Against a Specific Job Requirement")
    @PostMapping("/jobs/{jobId}/match")
    public ResponseEntity<?> matchCandidates(@RequestHeader("X-Recruiter-Token") String token, @PathVariable Long jobId) {
        try {
            return ResponseEntity.ok(workspaceService.matchCandidatesForJob(token, jobId));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    // FEATURE 30: Private Recruiter Notes & Activity Audit History
    @Operation(summary = "Get Private Candidate Notes & Recruiter Activity Audit History")
    @GetMapping("/notes-history")
    public ResponseEntity<?> getNotesAndHistory(@RequestHeader("X-Recruiter-Token") String token) {
        try {
            return ResponseEntity.ok(workspaceService.getNotesAndAuditHistory(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Save or Update Private Recruiter Notes for a Candidate")
    @PostMapping("/notes")
    public ResponseEntity<?> saveNotes(@RequestHeader("X-Recruiter-Token") String token, @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(workspaceService.savePrivateCandidateNotes(
                    token,
                    body.getOrDefault("githubUsername", ""),
                    body.getOrDefault("candidateName", ""),
                    body.getOrDefault("status", "Under Review"),
                    body.getOrDefault("notes", "")
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }
}
