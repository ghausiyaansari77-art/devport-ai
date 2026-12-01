package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.ResumeBulletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/bullets")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Feature 14: Evidence-Grounded AI Resume Bullet Generator APIs")
public class ResumeBulletController {

    @Autowired
    private ResumeBulletService bulletService;

    @Operation(summary = "Generate Project-Wise Resume Bullets & Action Verbs")
    @PostMapping("/generate/{username}/{repoName}")
    public ResponseEntity<?> generateBullets(@PathVariable String username, @PathVariable String repoName) {
        try {
            Map<String, Object> result = bulletService.generateProjectBullets(username.trim(), repoName.trim());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Bullet generation failed: " + e.getMessage()));
        }
    }
}
