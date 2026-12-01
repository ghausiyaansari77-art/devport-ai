package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.PortfolioTelemetryAndPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/portfolio/tools")
@CrossOrigin(origins = "*")
@Tag(name = "Module 4: Portfolio Builder & Developer Branding", description = "Features 35 & 36: Selectable-Text Vector ATS PDF Export & Privacy-First Portfolio Analytics")
public class PortfolioTelemetryAndPdfController {

    @Autowired
    private PortfolioTelemetryAndPdfService toolsService;

    // FEATURE 35: Download Selectable-Text Vector ATS PDF Resume
    @Operation(summary = "Export Selectable-Text Vector ATS PDF Resume")
    @GetMapping("/{username}/export-pdf")
    public ResponseEntity<byte[]> exportAtsPdf(
            @PathVariable String username,
            @RequestParam(defaultValue = "FAANG Classic") String template,
            @RequestParam(defaultValue = "summary,skills,projects,experience,education") String sections) {

        List<String> sectionList = Arrays.stream(sections.split(",")).map(String::trim).toList();
        byte[] pdfBytes = toolsService.generateSelectableAtsPdf(username, template, sectionList);
        toolsService.recordResumeDownload(username);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(username + "_ATS_Resume.pdf").build());
        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    // FEATURE 36: Privacy-Friendly Portfolio Analytics Endpoints
    @Operation(summary = "Get Privacy-Friendly Portfolio Analytics Dashboard")
    @GetMapping("/{username}/analytics")
    public ResponseEntity<?> getAnalytics(@PathVariable String username) {
        return ResponseEntity.ok(toolsService.getAnalyticsDashboard(username));
    }

    @Operation(summary = "Record Cookieless Portfolio View & Referral")
    @PostMapping("/{username}/analytics/view")
    public ResponseEntity<?> trackView(@PathVariable String username, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(toolsService.recordPortfolioView(
                username,
                body.getOrDefault("anonVisitorToken", "anon-session"),
                body.getOrDefault("referrer", "Direct")
        ));
    }

    @Operation(summary = "Record Project Click Event")
    @PostMapping("/{username}/analytics/project-click")
    public ResponseEntity<?> trackProjectClick(@PathVariable String username, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(toolsService.recordProjectClick(
                username,
                body.getOrDefault("projectName", "")
        ));
    }
}