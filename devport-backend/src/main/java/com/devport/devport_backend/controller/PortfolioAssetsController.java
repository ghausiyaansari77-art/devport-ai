package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.PortfolioAssetsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/portfolio/assets")
@CrossOrigin(origins = "*")
@Tag(name = "Module 4: Portfolio Builder & Developer Branding", description = "Features 37 & 38: Featured Repository Manager & Validated Social/Coding Profiles Hub")
public class PortfolioAssetsController {

    @Autowired
    private PortfolioAssetsService assetsService;

    @Operation(summary = "Get Featured Repository List & Social/Coding Profile Links")
    @GetMapping("/{username}")
    public ResponseEntity<?> getAssets(@PathVariable String username) {
        return ResponseEntity.ok(assetsService.getManagedAssets(username));
    }

    @Operation(summary = "Save Featured Repositories Order, Pinning & Hidden Flags")
    @PutMapping("/{username}/repositories")
    public ResponseEntity<?> saveRepos(
            @PathVariable String username,
            @RequestBody Map<String, List<Map<String, Object>>> body) {
        try {
            return ResponseEntity.ok(assetsService.saveManagedRepositories(
                    username,
                    body.getOrDefault("repositories", List.of())
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Validate & Save Developer Social & Coding Profile Links")
    @PutMapping("/{username}/social-links")
    public ResponseEntity<?> saveSocials(
            @PathVariable String username,
            @RequestBody Map<String, List<Map<String, Object>>> body) {
        try {
            return ResponseEntity.ok(assetsService.saveSocialLinks(
                    username,
                    body.getOrDefault("socialLinks", List.of())
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}