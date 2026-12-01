package com.devport.devport_backend.controller;

import com.devport.devport_backend.model.CareerRoadmapPlan;
import com.devport.devport_backend.service.CareerRoadmapService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/roadmap")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Feature 15: Personalized AI Career Roadmap & Progress Tracker APIs")
public class CareerRoadmapController {

    @Autowired
    private CareerRoadmapService roadmapService;

    @Operation(summary = "Get Saved Career Roadmap")
    @GetMapping("/{username}")
    public ResponseEntity<?> getRoadmap(@PathVariable String username) {
        CareerRoadmapPlan plan = roadmapService.getSavedRoadmap(username.trim());
        return ResponseEntity.ok(plan != null ? plan : Map.of("exists", false));
    }

    @Operation(summary = "Generate 4-Phase Personalized Career Roadmap")
    @PostMapping("/generate/{username}")
    public ResponseEntity<?> generateRoadmap(
            @PathVariable String username,
            @RequestParam(defaultValue = "Full Stack Developer") String targetRole) {
        try {
            CareerRoadmapPlan plan = roadmapService.generateCareerRoadmap(username.trim(), targetRole);
            return ResponseEntity.ok(plan);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Roadmap generation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Toggle Topic Completion Status in PostgreSQL")
    @PostMapping("/toggle-topic/{username}")
    public ResponseEntity<?> toggleTopic(@PathVariable String username, @RequestBody Map<String, String> body) {
        try {
            String topic = body.getOrDefault("topic", "");
            CareerRoadmapPlan updated = roadmapService.toggleTopicCompletion(username.trim(), topic);
            return ResponseEntity.ok(updated);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to update topic progress: " + e.getMessage()));
        }
    }
}

