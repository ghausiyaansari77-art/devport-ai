package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.InterviewPrepService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/career/interview")
@CrossOrigin(origins = "*")
@Tag(name = "AI Career Assistant", description = "Feature 17: Rubric-Based AI Interview Preparation & Mock Quiz APIs")
public class InterviewPrepController {

    @Autowired
    private InterviewPrepService interviewService;

    @Operation(summary = "Generate Tailored Mock Interview Questions & MCQs")
    @PostMapping("/generate/{username}")
    public ResponseEntity<?> generateSession(
            @PathVariable String username,
            @RequestParam(defaultValue = "Full Stack Developer") String role,
            @RequestParam(defaultValue = "Intermediate") String difficulty) {
        try {
            Map<String, Object> session = interviewService.generateInterviewSession(username.trim(), role, difficulty);
            return ResponseEntity.ok(session);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Interview generation failed: " + e.getMessage()));
        }
    }

    @Operation(summary = "Evaluate Candidate Answer Using 3-Pillar Rubric")
    @PostMapping("/evaluate")
    public ResponseEntity<?> evaluateAnswer(@RequestBody Map<String, String> payload) {
        try {
            String role = payload.getOrDefault("role", "Software Engineer");
            String question = payload.getOrDefault("question", "");
            String expected = payload.getOrDefault("expectedConcepts", "");
            String answer = payload.getOrDefault("answer", "");

            if (answer.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Please write your answer before submitting for rubric evaluation."));
            }

            Map<String, Object> evaluation = interviewService.evaluateCandidateAnswer(role, question, expected, answer);
            return ResponseEntity.ok(evaluation);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Answer evaluation failed: " + e.getMessage()));
        }
    }
}
