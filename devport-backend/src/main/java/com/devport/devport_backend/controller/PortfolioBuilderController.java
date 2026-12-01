package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.PortfolioBuilderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/portfolio")
@CrossOrigin(origins = "*")
@Tag(name = "Module 4: Portfolio Builder & Developer Branding", description = "Features 31–34: Dynamic Portfolio, Themes, Drag-and-Drop Customization & Public Sharing APIs")
public class PortfolioBuilderController {

    @Autowired
    private PortfolioBuilderService portfolioService;

    @Operation(summary = "Generate or Load Full Developer Portfolio")
    @GetMapping("/{username}")
    public ResponseEntity<?> getPortfolio(@PathVariable String username) {
        try {
            return ResponseEntity.ok(portfolioService.buildFullPortfolio(username));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Portfolio generation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Public Shared Portfolio Lookup by Custom Slug")
    @GetMapping("/public/{slug}")
    public ResponseEntity<?> getPublicPortfolio(@PathVariable String slug) {
        try {
            return ResponseEntity.ok(portfolioService.getPublicPortfolioBySlug(slug));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Save Theme, Layout, Drag-and-Drop Section Order, Featured Repos & Public Sharing Settings")
    @PutMapping("/{username}/customize")
    public ResponseEntity<?> savePortfolioTheme(
            @PathVariable String username,
            @RequestBody Map<String, Object> updates) {
        try {
            return ResponseEntity.ok(portfolioService.saveThemeAndBranding(username, updates));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}