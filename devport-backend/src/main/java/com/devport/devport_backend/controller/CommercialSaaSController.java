package com.devport.devport_backend.controller;

import com.devport.devport_backend.service.CommercialSaaSService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/enterprise/governance")
@CrossOrigin(origins = "*")
@Tag(name = "Part 8: Commercial SaaS & Enterprise Governance (Features 41-48)", description = "Sync Scheduler, AI History, Notifications, Admin Console, Billing, AI Cost Telemetry, Data Export & Audit Logs")
public class CommercialSaaSController {

    @Autowired
    private CommercialSaaSService governanceService;

    @Operation(summary = "Get Complete Commercial SaaS Governance Dashboard (Features 41-48)")
    @GetMapping("/{username}")
    public ResponseEntity<?> getDashboard(@PathVariable String username) {
        return ResponseEntity.ok(governanceService.getEnterpriseGovernanceSnapshot(username));
    }

    @Operation(summary = "Feature 41: Update or Trigger GitHub Sync Scheduler")
    @PostMapping("/{username}/sync-scheduler")
    public ResponseEntity<?> syncScheduler(@PathVariable String username, @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(governanceService.updateOrTriggerSyncScheduler(
                username,
                Boolean.TRUE.equals(body.get("autoSyncEnabled")),
                String.valueOf(body.getOrDefault("syncFrequency", "EVERY_6_HOURS")),
                Boolean.TRUE.equals(body.get("runNow"))
        ));
    }

    @Operation(summary = "Feature 42: Archive AI Analysis Report Snapshot")
    @PostMapping("/{username}/ai-history")
    public ResponseEntity<?> archiveReport(@PathVariable String username, @RequestBody Map<String, Object> body) {
        int score = body.get("score") instanceof Number n ? n.intValue() : 85;
        return ResponseEntity.ok(governanceService.saveAiReportSnapshot(
                username,
                String.valueOf(body.getOrDefault("category", "CUSTOM_AI_AUDIT")),
                String.valueOf(body.getOrDefault("summary", "Verified AI diagnostic snapshot.")),
                score
        ));
    }

    @Operation(summary = "Feature 43: Mark All Notifications Read")
    @PostMapping("/{username}/notifications/read-all")
    public ResponseEntity<?> markReadAll(@PathVariable String username) {
        return ResponseEntity.ok(governanceService.markAllNotificationsRead(username));
    }

    @Operation(summary = "Feature 44: Admin Toggle Platform User Status")
    @PostMapping("/{username}/admin/users/{userId}/toggle")
    public ResponseEntity<?> adminToggleUser(@PathVariable String username, @PathVariable Long userId) {
        return ResponseEntity.ok(governanceService.adminToggleUserStatus(username, userId));
    }

    @Operation(summary = "Feature 45: Switch SaaS Subscription Tier")
    @PostMapping("/{username}/subscription")
    public ResponseEntity<?> updatePlan(@PathVariable String username, @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(governanceService.updateSubscriptionPlan(
                username,
                body.getOrDefault("planTier", "FREE_STARTER")
        ));
    }

    @Operation(summary = "Feature 47A: Export Full GDPR JSON Personal Data Archive")
    @GetMapping("/{username}/data-export")
    public ResponseEntity<?> exportData(@PathVariable String username) {
        return ResponseEntity.ok(governanceService.exportCompleteUserDataBundle(username));
    }

    @Operation(summary = "Feature 47B: Purge Workspace Personal Data")
    @DeleteMapping("/{username}/data-purge")
    public ResponseEntity<?> purgeData(@PathVariable String username) {
        return ResponseEntity.ok(governanceService.purgeUserWorkspaceData(username));
    }
}
