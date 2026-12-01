package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.ExecutiveBioProfile;
import com.devport.devport_backend.service.ExecutiveBioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/bio")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Feature 11: Evidence-Grounded AI Executive Bio Generator APIs")
public class ExecutiveBioController {

    @Autowired
    private ExecutiveBioService bioService;

    @Operation(summary = "Get Saved Executive Bios")
    @GetMapping("/{username}")
    public ResponseEntity<?> getSavedBio(@PathVariable String username) {
        ExecutiveBioProfile profile = bioService.getSavedBio(username.trim());
        return ResponseEntity.ok(profile != null ? profile : Map.of("exists", false));
    }

    @Operation(summary = "Generate 4 Tailored Developer Bios")
    @PostMapping("/generate/{username}")
    public ResponseEntity<?> generateBios(
            @PathVariable String username,
            @RequestParam(defaultValue = "Full Stack Developer") String role,
            @RequestParam(defaultValue = "Executive & Confident") String tone) {
        try {
            ExecutiveBioProfile generated = bioService.generateExecutiveBios(username.trim(), role, tone);
            return ResponseEntity.ok(generated);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Bio generation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Save Edited Executive Bios to PostgreSQL")
    @PutMapping("/save/{username}")
    public ResponseEntity<?> saveEditedBios(@PathVariable String username, @RequestBody ExecutiveBioProfile payload) {
        try {
            ExecutiveBioProfile saved = bioService.saveEditedBios(username.trim(), payload);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to save edited bios: " + e.getMessage()));
        }
    }
}
