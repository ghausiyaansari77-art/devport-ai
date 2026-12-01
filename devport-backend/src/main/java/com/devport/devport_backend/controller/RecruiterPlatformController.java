package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.RecruiterPlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/recruiter")
@CrossOrigin(origins = "*")
@Tag(name = "Module 3: Recruiter Intelligence Platform", description = "Features 21 & 22: Recruiter Auth, RBAC Sessions & Hiring Dashboard APIs")
public class RecruiterPlatformController {

    @Autowired
    private RecruiterPlatformService recruiterService;

    @Operation(summary = "Register New Recruiter Account")
    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.registerRecruiter(
                    body.getOrDefault("fullName", ""),
                    body.getOrDefault("email", ""),
                    body.getOrDefault("password", ""),
                    body.getOrDefault("companyName", ""),
                    body.getOrDefault("designation", "")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Verify Recruiter Email")
    @PostMapping("/auth/verify-email")
    public ResponseEntity<?> verifyEmail(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.verifyEmail(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("code", "")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Recruiter Login")
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.loginRecruiter(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("password", "")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Recruiter Logout")
    @PostMapping("/auth/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "X-Recruiter-Token", required = false) String token) {
        recruiterService.logoutRecruiter(token);
        return ResponseEntity.ok(Map.of("loggedOut", true));
    }

    @Operation(summary = "Forgot Password - Generate Reset Token")
    @PostMapping("/auth/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.initiateForgotPassword(body.getOrDefault("email", "")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Complete Password Reset")
    @PostMapping("/auth/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.completePasswordReset(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("resetToken", ""),
                    body.getOrDefault("newPassword", "")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Update Recruiter Profile")
    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @RequestHeader("X-Recruiter-Token") String token,
            @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.updateRecruiterProfile(
                    token,
                    body.get("fullName"),
                    body.get("companyName"),
                    body.get("designation")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Get Recruiter Dashboard Metrics & Pipeline")
    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboard(@RequestHeader("X-Recruiter-Token") String token) {
        try {
            return ResponseEntity.ok(recruiterService.getRecruiterDashboard(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Save, Shortlist or Log Viewed Candidate")
    @PostMapping("/candidates/track")
    public ResponseEntity<?> trackCandidate(
            @RequestHeader("X-Recruiter-Token") String token,
            @RequestBody Map<String, Object> body) {
        try {
            return ResponseEntity.ok(recruiterService.trackCandidateAction(
                    token,
                    (String) body.get("githubUsername"),
                    (String) body.get("candidateName"),
                    (String) body.get("languages"),
                    body.get("healthScore") instanceof Integer ? (Integer) body.get("healthScore") : 70,
                    Boolean.TRUE.equals(body.get("save")),
                    Boolean.TRUE.equals(body.get("shortlist"))));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Toggle Candidate Shortlist Status")
    @PostMapping("/candidates/{id}/toggle-shortlist")
    public ResponseEntity<?> toggleShortlist(
            @RequestHeader("X-Recruiter-Token") String token,
            @PathVariable Long id) {
        try {
            return ResponseEntity.ok(recruiterService.toggleShortlist(token, id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Update Candidate Shortlist Category, Status, Collection & Notes")
    @PutMapping("/candidates/{id}/crm")
    public ResponseEntity<?> updateCandidateCrm(
            @RequestHeader("X-Recruiter-Token") String token,
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.updateCandidateCrmDetails(
                    token,
                    id,
                    body.get("shortlistCategory"),
                    body.get("shortlistStatus"),
                    body.get("collectionName"),
                    body.get("recruiterNotes")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Remove Candidate from Saved Profiles")
    @DeleteMapping("/candidates/{id}")
    public ResponseEntity<?> removeCandidate(
            @RequestHeader("X-Recruiter-Token") String token,
            @PathVariable Long id) {
        try {
            return ResponseEntity.ok(recruiterService.removeSavedCandidate(token, id));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Post Active Job Requirement")
    @PostMapping("/jobs")
    public ResponseEntity<?> addJob(
            @RequestHeader("X-Recruiter-Token") String token,
            @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(recruiterService.addJobRequirement(
                    token,
                    body.getOrDefault("roleTitle", "Software Engineer"),
                    body.getOrDefault("requiredSkills", ""),
                    body.getOrDefault("experienceLevel", "SDE-1 / Mid-Level")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }
}
