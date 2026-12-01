package com.devport.devport_backend.service;

import com.devport.devport_backend.model.*;
import com.devport.devport_backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecruiterPlatformService {

    @Autowired
    private RecruiterAccountRepository accountRepository;

    @Autowired
    private RecruiterCandidateRepository candidateRepository;

    @Autowired
    private RecruiterJobRepository jobRepository;

    // FEATURE 21: Registration with Email Verification Code
    public Map<String, Object> registerRecruiter(String fullName, String email, String password, String companyName, String designation) {
        if (accountRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new RuntimeException("An account with this email already exists.");
        }

        String code = String.valueOf(100000 + new Random().nextInt(900000));
        RecruiterAccount acc = new RecruiterAccount();
        acc.setFullName(fullName.trim());
        acc.setEmail(email.trim().toLowerCase());
        acc.setPasswordHash(hashPassword(password));
        acc.setCompanyName(companyName != null && !companyName.isBlank() ? companyName.trim() : "Tech Hiring Org");
        acc.setDesignation(designation != null && !designation.isBlank() ? designation.trim() : "Technical Recruiter");
        acc.setRole("RECRUITER");
        acc.setEmailVerified(false);
        acc.setVerificationCode(code);
        acc.setCreatedAt(LocalDateTime.now().toString());

        accountRepository.save(acc);

        return Map.of(
                "message", "Recruiter registered! Verify email using the 6-digit code.",
                "email", acc.getEmail(),
                "demoVerificationCode", code
        );
    }

    public Map<String, Object> verifyEmail(String email, String code) {
        RecruiterAccount acc = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Recruiter account not found."));

        if (!code.trim().equals(acc.getVerificationCode())) {
            throw new RuntimeException("Invalid verification code.");
        }

        acc.setEmailVerified(true);
        acc.setVerificationCode(null);
        accountRepository.save(acc);

        return Map.of("verified", true, "message", "Email verified successfully! You can now log in.");
    }

    public Map<String, Object> loginRecruiter(String email, String password) {
        RecruiterAccount acc = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Invalid email or password."));

        if (!acc.getPasswordHash().equals(hashPassword(password))) {
            throw new RuntimeException("Invalid email or password.");
        }

        if (!acc.isEmailVerified()) {
            throw new RuntimeException("Please verify your email first. Verification Code: " + acc.getVerificationCode());
        }

        String sessionToken = UUID.randomUUID().toString();
        acc.setActiveSessionToken(sessionToken);
        accountRepository.save(acc);

        return buildSessionPayload(acc);
    }

    public void logoutRecruiter(String token) {
        if (token == null || token.isBlank()) return;
        accountRepository.findByActiveSessionToken(token).ifPresent(acc -> {
            acc.setActiveSessionToken(null);
            accountRepository.save(acc);
        });
    }

    public Map<String, Object> initiateForgotPassword(String email) {
        RecruiterAccount acc = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("No recruiter account found with this email."));

        String resetToken = "RST-" + (100000 + new Random().nextInt(900000));
        acc.setResetToken(resetToken);
        accountRepository.save(acc);

        return Map.of(
                "message", "Password reset token generated.",
                "demoResetToken", resetToken
        );
    }

    public Map<String, Object> completePasswordReset(String email, String resetToken, String newPassword) {
        RecruiterAccount acc = accountRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new RuntimeException("Account not found."));

        if (acc.getResetToken() == null || !acc.getResetToken().equals(resetToken.trim())) {
            throw new RuntimeException("Invalid or expired password reset token.");
        }

        acc.setPasswordHash(hashPassword(newPassword));
        acc.setResetToken(null);
        accountRepository.save(acc);

        return Map.of("resetSuccess", true, "message", "Password updated successfully! Please log in.");
    }

    public RecruiterAccount updateRecruiterProfile(String token, String fullName, String companyName, String designation) {
        RecruiterAccount acc = requireValidRecruiter(token);
        if (fullName != null && !fullName.isBlank()) acc.setFullName(fullName.trim());
        if (companyName != null && !companyName.isBlank()) acc.setCompanyName(companyName.trim());
        if (designation != null && !designation.isBlank()) acc.setDesignation(designation.trim());
        return accountRepository.save(acc);
    }
        // FEATURE 22, 27 & 28: Recruiter Dashboard, Shortlisting & Saved Collections
    public Map<String, Object> getRecruiterDashboard(String token) {
        RecruiterAccount acc = requireValidRecruiter(token);
        String email = acc.getEmail();

        List<RecruiterCandidateEntry> allCandidates = candidateRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(email);
        List<RecruiterJobRequirement> allJobs = jobRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(email);

        long savedCount = allCandidates.stream().filter(RecruiterCandidateEntry::isSaved).count();
        long shortlistedCount = allCandidates.stream().filter(RecruiterCandidateEntry::isShortlisted).count();
        long activeJobsCount = allJobs.stream().filter(RecruiterJobRequirement::isActive).count();

        Set<String> desiredSkills = new HashSet<>();
        for (RecruiterJobRequirement j : allJobs) {
            if (j.isActive() && j.getRequiredSkillsCsv() != null) {
                for (String s : j.getRequiredSkillsCsv().split(",")) {
                    if (!s.trim().isEmpty()) desiredSkills.add(s.trim().toLowerCase());
                }
            }
        }

        long matchedCandidates = 0;
        for (RecruiterCandidateEntry c : allCandidates) {
            String langs = (c.getPrimaryLanguages() != null ? c.getPrimaryLanguages() : "").toLowerCase();
            boolean hasMatch = desiredSkills.stream().anyMatch(langs::contains);
            if (hasMatch || desiredSkills.isEmpty()) matchedCandidates++;
        }

        // Group Saved Candidates by Collection Name (Feature 28)
        Map<String, List<RecruiterCandidateEntry>> collectionsMap = new LinkedHashMap<>();
        for (RecruiterCandidateEntry c : allCandidates) {
            if (c.isSaved()) {
                String col = (c.getCollectionName() != null && !c.getCollectionName().isBlank())
                        ? c.getCollectionName()
                        : "General Talent Pool";
                collectionsMap.computeIfAbsent(col, k -> new ArrayList<>()).add(c);
            }
        }

        List<String> recentActivity = new ArrayList<>();
        for (RecruiterCandidateEntry c : allCandidates) {
            if (recentActivity.size() != 6) {
                String action = c.isShortlisted() ? "Shortlisted" : c.isSaved() ? "Saved" : "Viewed";
                recentActivity.add(action + " @" + c.getGithubUsername() + " (" + c.getPrimaryLanguages() + ")");
            }
        }

        Map<String, Object> dash = new LinkedHashMap<>();
        dash.put("profile", buildSessionPayload(acc));
        dash.put("savedCandidatesCount", savedCount);
        dash.put("shortlistedCount", shortlistedCount);
        dash.put("activeJobsCount", activeJobsCount);
        dash.put("recentProfilesCount", allCandidates.size());
        dash.put("candidateMatchesCount", matchedCandidates);
        dash.put("candidates", allCandidates);
        dash.put("savedCollections", collectionsMap);
        dash.put("jobs", allJobs);
        dash.put("recentActivity", recentActivity);
        return dash;
    }

    public Map<String, Object> trackCandidateAction(String token, String githubUsername, String candidateName,
                                                    String languages, int healthScore, boolean saveFlag, boolean shortlistFlag) {
        RecruiterAccount acc = requireValidRecruiter(token);
        RecruiterCandidateEntry entry = candidateRepository
                .findByRecruiterEmailIgnoreCaseAndGithubUsernameIgnoreCase(acc.getEmail(), githubUsername)
                .orElse(new RecruiterCandidateEntry());

        entry.setRecruiterEmail(acc.getEmail());
        entry.setGithubUsername(githubUsername.trim());
        entry.setCandidateName(candidateName != null && !candidateName.isBlank() ? candidateName : githubUsername);
        entry.setPrimaryLanguages(languages != null && !languages.isBlank() ? languages : "General Software");
        entry.setHealthScore(healthScore);
        if (entry.getShortlistCategory() == null) entry.setShortlistCategory("Full Stack");
        if (entry.getShortlistStatus() == null) entry.setShortlistStatus("Under Review");
        if (entry.getCollectionName() == null) entry.setCollectionName("General Talent Pool");

        if (saveFlag) entry.setSaved(true);
        if (shortlistFlag) {
            entry.setSaved(true);
            entry.setShortlisted(true);
        }
        entry.setLastViewedAt(LocalDateTime.now().toString());
        candidateRepository.save(entry);

        return getRecruiterDashboard(token);
    }

    public Map<String, Object> toggleShortlist(String token, Long candidateId) {
        requireValidRecruiter(token);
        RecruiterCandidateEntry entry = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate record not found."));
        entry.setShortlisted(!entry.isShortlisted());
        if (entry.isShortlisted()) {
            entry.setSaved(true);
            if (entry.getShortlistCategory() == null) entry.setShortlistCategory("Full Stack");
            if (entry.getShortlistStatus() == null) entry.setShortlistStatus("Under Review");
        }
        candidateRepository.save(entry);
        return getRecruiterDashboard(token);
    }

    // FEATURE 27 & 28: Update Category, Status, Collection & Recruiter Notes
    public Map<String, Object> updateCandidateCrmDetails(String token, Long candidateId,
                                                         String category, String status,
                                                         String collectionName, String notes) {
        requireValidRecruiter(token);
        RecruiterCandidateEntry entry = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate record not found."));

        if (category != null && !category.isBlank()) entry.setShortlistCategory(category.trim());
        if (status != null && !status.isBlank()) entry.setShortlistStatus(status.trim());
        if (collectionName != null && !collectionName.isBlank()) entry.setCollectionName(collectionName.trim());
        if (notes != null) entry.setRecruiterNotes(notes.trim());

        candidateRepository.save(entry);
        return getRecruiterDashboard(token);
    }

    // FEATURE 28: Remove Saved Profile Completely
    public Map<String, Object> removeSavedCandidate(String token, Long candidateId) {
        requireValidRecruiter(token);
        candidateRepository.deleteById(candidateId);
        return getRecruiterDashboard(token);
    }

        public Map<String, Object> addJobRequirement(String token, String roleTitle, String skillsCsv, String expLevel) {
        RecruiterAccount acc = requireValidRecruiter(token);
        RecruiterJobRequirement job = new RecruiterJobRequirement();
        job.setRecruiterEmail(acc.getEmail());
        job.setRoleTitle(roleTitle.trim());
        job.setRequiredSkillsCsv(skillsCsv.trim());
        job.setExperienceLevel(expLevel != null && !expLevel.isBlank() ? expLevel.trim() : "Mid-Level / SDE");
        job.setActive(true);
        job.setCreatedAt(LocalDateTime.now().toString());
        jobRepository.save(job);
        return getRecruiterDashboard(token);
    }



    private RecruiterAccount requireValidRecruiter(String token) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Unauthorized: Missing Recruiter Session Token.");
        }
        return accountRepository.findByActiveSessionToken(token)
                .orElseThrow(() -> new RuntimeException("Unauthorized: Session expired or invalid."));
    }

    private Map<String, Object> buildSessionPayload(RecruiterAccount acc) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("token", acc.getActiveSessionToken());
        map.put("email", acc.getEmail());
        map.put("fullName", acc.getFullName());
        map.put("companyName", acc.getCompanyName());
        map.put("designation", acc.getDesignation());
        map.put("role", acc.getRole());
        return map;
    }

    private String hashPassword(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            return raw;
        }
    }
}
