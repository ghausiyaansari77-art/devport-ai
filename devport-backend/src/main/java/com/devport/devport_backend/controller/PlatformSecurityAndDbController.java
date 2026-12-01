package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.PlatformSecurityAndDbService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform")
@CrossOrigin(origins = "*")
@Tag(name = "Part 5: Platform Engineering (Auth, RBAC & PostgreSQL Governance)", description = "GitHub OAuth, Role-Based Access Control, Account Deletion & 12-Table DB Health APIs")
public class PlatformSecurityAndDbController {

    @Autowired
    private PlatformSecurityAndDbService platformService;

    @Operation(summary = "Register Account with Role (DEVELOPER, RECRUITER, ADMIN)")
    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(platformService.registerUser(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("fullName", ""),
                    body.getOrDefault("password", ""),
                    body.getOrDefault("role", "DEVELOPER"),
                    body.getOrDefault("githubUsername", "")
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Email & Password Login")
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(platformService.loginWithEmail(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("password", "")
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "GitHub OAuth / Personal Token Sign-In")
    @PostMapping("/auth/github-oauth")
    public ResponseEntity<?> githubOAuth(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(platformService.loginWithGitHubOAuth(
                    body.getOrDefault("githubToken", ""),
                    body.getOrDefault("githubUsername", "")
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Initiate Password Reset")
    @PostMapping("/auth/reset-request")
    public ResponseEntity<?> resetRequest(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(platformService.initiatePasswordReset(body.getOrDefault("email", "")));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Complete Password Reset")
    @PostMapping("/auth/reset-confirm")
    public ResponseEntity<?> resetConfirm(@RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(platformService.completePasswordReset(
                    body.getOrDefault("email", ""),
                    body.getOrDefault("code", ""),
                    body.getOrDefault("newPassword", "")
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "GDPR Account Deletion (Permanent Erasure)")
    @DeleteMapping("/auth/account")
    public ResponseEntity<?> deleteAccount(@RequestHeader("X-Auth-Token") String token) {
        try {
            return ResponseEntity.ok(platformService.deleteAccount(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Inspect RBAC Permissions & PostgreSQL Schema Health")
    @GetMapping("/system/db-health")
    public ResponseEntity<?> inspectDb(@RequestHeader("X-Auth-Token") String token) {
        try {
            return ResponseEntity.ok(platformService.inspectDatabaseAndRbacHealth(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }
}