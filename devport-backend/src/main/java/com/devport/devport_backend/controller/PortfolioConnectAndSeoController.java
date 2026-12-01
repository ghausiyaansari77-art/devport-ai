package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.PortfolioConnectAndSeoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/portfolio/connect")
@CrossOrigin(origins = "*")
@Tag(name = "Module 4: Portfolio Builder & Developer Branding", description = "Features 39 & 40: Contact & Recruiter Connect Inbox + SEO, OpenGraph & XML Sitemap APIs")
public class PortfolioConnectAndSeoController {

    @Autowired
    private PortfolioConnectAndSeoService connectSeoService;

    @Operation(summary = "Get Availability Governance, Contact Privacy, Recruiter Inbox & SEO Settings")
    @GetMapping("/{username}")
    public ResponseEntity<?> getState(@PathVariable String username) {
        return ResponseEntity.ok(connectSeoService.getConnectAndSeoState(username));
    }

    @Operation(summary = "Update Availability Status, Contact Privacy & SEO Indexing Settings")
    @PutMapping("/{username}/settings")
    public ResponseEntity<?> updateSettings(@PathVariable String username, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(connectSeoService.updateGovernanceAndSeo(username, body));
    }

    @Operation(summary = "Submit Recruiter Inquiry Message to Developer")
    @PostMapping("/{username}/inquiry")
    public ResponseEntity<?> sendInquiry(@PathVariable String username, @RequestBody Map<String, String> body) {
        try {
            return ResponseEntity.ok(connectSeoService.submitRecruiterInquiry(username, body));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @Operation(summary = "Mark Recruiter Inquiry as Read")
    @PostMapping("/{username}/inquiry/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable String username, @PathVariable Long id) {
        return ResponseEntity.ok(connectSeoService.markInquiryRead(username, id));
    }

    @Operation(summary = "Dynamic XML Sitemap for Search Engine Discovery")
    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> getXmlSitemap(@RequestParam(defaultValue = "http://localhost:5173") String origin) {
        return ResponseEntity.ok(connectSeoService.generateDynamicXmlSitemap(origin));
    }
}

