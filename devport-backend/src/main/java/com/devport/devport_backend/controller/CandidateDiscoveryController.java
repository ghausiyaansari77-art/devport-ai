package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.CandidateDiscoveryProfile;
import com.devport.devport_backend.service.CandidateDiscoveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/discovery")
@CrossOrigin(origins = "*")
@Tag(name = "Module 3: Recruiter Intelligence Platform", description = "Features 23 & 24: Privacy-First Candidate Search & Complete Profile Viewer APIs")
public class CandidateDiscoveryController {

    @Autowired
    private CandidateDiscoveryService discoveryService;

    @Operation(summary = "Get Developer Opt-In Consent Status")
    @GetMapping("/consent/{username}")
    public ResponseEntity<?> getConsent(@PathVariable String username) {
        CandidateDiscoveryProfile prof = discoveryService.getConsentStatus(username.trim());
        return ResponseEntity.ok(prof != null ? prof : Map.of("openToRecruiters", false));
    }

    @Operation(summary = "Update Developer Opt-In Privacy & Discovery Settings")
    @PostMapping("/consent/{username}")
    public ResponseEntity<?> updateConsent(@PathVariable String username, @RequestBody Map<String, Object> body) {
        try {
            boolean open = Boolean.TRUE.equals(body.get("openToRecruiters"));
            boolean shareLoc = Boolean.TRUE.equals(body.get("shareLocationConsent"));
            String role = (String) body.getOrDefault("developerRole", "Full Stack Developer");
            String exp = (String) body.getOrDefault("experienceLevel", "1-3 Years");
            String skills = (String) body.getOrDefault("technicalSkillsCsv", "");

            CandidateDiscoveryProfile saved = discoveryService.updateCandidateConsent(
                    username.trim(), open, shareLoc, role, exp, skills
            );
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Consent update failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Search Consented Candidates with Multi-Criteria Filters")
    @GetMapping("/search")
    public ResponseEntity<List<CandidateDiscoveryProfile>> searchCandidates(
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String experience,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer minRepos,
            @RequestParam(required = false) Boolean portfolioOnly) {

        return ResponseEntity.ok(discoveryService.searchConsentedCandidates(
                language, skill, role, experience, location, minRepos, portfolioOnly
        ));
    }

    @Operation(summary = "View Complete 360-Degree Consented Candidate Dossier")
    @GetMapping("/dossier/{username}")
    public ResponseEntity<?> viewCandidateDossier(@PathVariable String username) {
        try {
            return ResponseEntity.ok(discoveryService.getCompleteCandidateDossier(username.trim()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
