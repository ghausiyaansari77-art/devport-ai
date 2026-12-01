package com.devport.devport_backend.service;

import com.devport.devport_backend.model.*;
import com.devport.devport_backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class RecruiterWorkspaceService {

    @Autowired
    private RecruiterAccountRepository accountRepository;

    @Autowired
    private RecruiterJobRepository jobRepository;

    @Autowired
    private RecruiterCandidateRepository candidateRepository;

    @Autowired
    private CandidateDiscoveryRepository discoveryRepository;

    @Autowired
    private RecruiterActivityRepository activityRepository;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // FEATURE 29: Create, Edit, Delete Job Requirements & Match Candidates
    public List<RecruiterJobRequirement> getJobs(String token) {
        RecruiterAccount acc = requireValidRecruiter(token);
        return jobRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(acc.getEmail());
    }

    public List<RecruiterJobRequirement> createJob(String token, String roleTitle, String reqSkills,
                                                   String prefSkills, String jobDesc, String expLevel) {
        RecruiterAccount acc = requireValidRecruiter(token);
        RecruiterJobRequirement job = new RecruiterJobRequirement();
        job.setRecruiterEmail(acc.getEmail());
        job.setRoleTitle(roleTitle.trim());
        job.setRequiredSkillsCsv(reqSkills.trim());
        job.setPreferredSkillsCsv(prefSkills != null ? prefSkills.trim() : "");
        job.setJobDescription(jobDesc != null ? jobDesc.trim() : "");
        job.setExperienceLevel(expLevel != null && !expLevel.isBlank() ? expLevel.trim() : "SDE-1 / Mid-Level");
        job.setActive(true);
        job.setCreatedAt(LocalDateTime.now().format(FMT));
        jobRepository.save(job);

        logActivity(acc.getEmail(), "JOB_CREATED", job.getRoleTitle(), "Created job requirement with skills: " + job.getRequiredSkillsCsv());
        return jobRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(acc.getEmail());
    }

    public List<RecruiterJobRequirement> updateJob(String token, Long jobId, String roleTitle, String reqSkills,
                                                   String prefSkills, String jobDesc, String expLevel) {
        RecruiterAccount acc = requireValidRecruiter(token);
        RecruiterJobRequirement job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job requirement not found."));

        if (!job.getRecruiterEmail().equalsIgnoreCase(acc.getEmail())) {
            throw new RuntimeException("Unauthorized: Cannot modify another recruiter's job.");
        }

        if (roleTitle != null && !roleTitle.isBlank()) job.setRoleTitle(roleTitle.trim());
        if (reqSkills != null && !reqSkills.isBlank()) job.setRequiredSkillsCsv(reqSkills.trim());
        if (prefSkills != null) job.setPreferredSkillsCsv(prefSkills.trim());
        if (jobDesc != null) job.setJobDescription(jobDesc.trim());
        if (expLevel != null && !expLevel.isBlank()) job.setExperienceLevel(expLevel.trim());
        jobRepository.save(job);

        logActivity(acc.getEmail(), "JOB_UPDATED", job.getRoleTitle(), "Updated job requirements & skills.");
        return jobRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(acc.getEmail());
    }

    public List<RecruiterJobRequirement> deleteJob(String token, Long jobId) {
        RecruiterAccount acc = requireValidRecruiter(token);
        jobRepository.findById(jobId).ifPresent(job -> {
            if (job.getRecruiterEmail().equalsIgnoreCase(acc.getEmail())) {
                jobRepository.delete(job);
                logActivity(acc.getEmail(), "JOB_DELETED", job.getRoleTitle(), "Removed job requirement.");
            }
        });
        return jobRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(acc.getEmail());
    }

    // Match Consented & Saved Candidates Against a Specific Job Requirement
    public Map<String, Object> matchCandidatesForJob(String token, Long jobId) {
        RecruiterAccount acc = requireValidRecruiter(token);
        RecruiterJobRequirement job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job requirement not found."));

        List<String> requiredTokens = parseTokens(job.getRequiredSkillsCsv());
        List<String> preferredTokens = parseTokens(job.getPreferredSkillsCsv());

        // Combine recruiter's pipeline candidates + consented discovery pool
        Map<String, Map<String, String>> candidatePool = new LinkedHashMap<>();

        for (RecruiterCandidateEntry c : candidateRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(acc.getEmail())) {
            candidatePool.put(c.getGithubUsername().toLowerCase(), Map.of(
                    "username", c.getGithubUsername(),
                    "name", c.getCandidateName() != null ? c.getCandidateName() : c.getGithubUsername(),
                    "skills", c.getPrimaryLanguages() != null ? c.getPrimaryLanguages() : "",
                    "source", "Saved Pipeline"
            ));
        }
        for (CandidateDiscoveryProfile d : discoveryRepository.findByOpenToRecruitersTrueOrderByIdDesc()) {
            candidatePool.putIfAbsent(d.getGithubUsername().toLowerCase(), Map.of(
                    "username", d.getGithubUsername(),
                    "name", d.getFullName() != null ? d.getFullName() : d.getGithubUsername(),
                    "skills", (d.getTechnicalSkillsCsv() + ", " + d.getPrimaryLanguagesCsv()),
                    "source", "Consented Directory"
            ));
        }

        List<Map<String, Object>> rankedMatches = new ArrayList<>();
        for (Map<String, String> cand : candidatePool.values()) {
            String candSkillsLower = cand.get("skills").toLowerCase();
            List<String> matchedReq = new ArrayList<>();
            List<String> missingReq = new ArrayList<>();
            List<String> matchedPref = new ArrayList<>();

            for (String req : requiredTokens) {
                if (candSkillsLower.contains(req.toLowerCase())) {
                    matchedReq.add(req);
                } else {
                    missingReq.add(req);
                }
            }
            for (String pref : preferredTokens) {
                if (candSkillsLower.contains(pref.toLowerCase())) {
                    matchedPref.add(pref);
                }
            }

            int reqScore = requiredTokens.isEmpty() ? 70 : (int) Math.round(((double) matchedReq.size() / requiredTokens.size()) * 80);
            int prefBonus = preferredTokens.isEmpty() ? 10 : (int) Math.round(((double) matchedPref.size() / preferredTokens.size()) * 20);
            int totalScore = Math.min(100, reqScore + prefBonus);

            Map<String, Object> matchRow = new LinkedHashMap<>();
            matchRow.put("githubUsername", cand.get("username"));
            matchRow.put("candidateName", cand.get("name"));
            matchRow.put("source", cand.get("source"));
            matchRow.put("matchScore", totalScore);
            matchRow.put("matchedRequired", matchedReq);
            matchRow.put("missingRequired", missingReq);
            matchRow.put("matchedPreferred", matchedPref);
            rankedMatches.add(matchRow);
        }

        rankedMatches.sort((a, b) -> Integer.compare((Integer) b.get("matchScore"), (Integer) a.get("matchScore")));

        logActivity(acc.getEmail(), "JOB_MATCHING_COMPLETED", job.getRoleTitle(),
                "Evaluated " + rankedMatches.size() + " candidates against job requirements.");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("job", job);
        response.put("matches", rankedMatches);
        return response;
    }

    // FEATURE 30: Private Recruiter Notes & Persistent Audit Activity History
    public Map<String, Object> savePrivateCandidateNotes(String token, String githubUsername, String candidateName, String status, String notes) {
        RecruiterAccount acc = requireValidRecruiter(token);
        String email = acc.getEmail();

        RecruiterCandidateEntry entry = candidateRepository
                .findByRecruiterEmailIgnoreCaseAndGithubUsernameIgnoreCase(email, githubUsername.trim())
                .orElse(new RecruiterCandidateEntry());

        entry.setRecruiterEmail(email);
        entry.setGithubUsername(githubUsername.trim());
        entry.setCandidateName(candidateName != null && !candidateName.isBlank() ? candidateName.trim() : githubUsername.trim());
        if (entry.getPrimaryLanguages() == null) entry.setPrimaryLanguages("Verified Portfolio");
        entry.setSaved(true);
        if (status != null && !status.isBlank()) entry.setShortlistStatus(status.trim());
        entry.setRecruiterNotes(notes != null ? notes.trim() : "");
        entry.setLastViewedAt(LocalDateTime.now().format(FMT));
        candidateRepository.save(entry);

        logActivity(email, "NOTES_UPDATED", "@" + githubUsername.trim(),
                "Updated private recruiter notes (Status: " + entry.getShortlistStatus() + ").");

        return getNotesAndAuditHistory(token);
    }

    public Map<String, Object> recordExplicitActivity(String token, String actionType, String targetSubject, String details) {
        RecruiterAccount acc = requireValidRecruiter(token);
        logActivity(acc.getEmail(), actionType, targetSubject, details);
        return getNotesAndAuditHistory(token);
    }

    public Map<String, Object> getNotesAndAuditHistory(String token) {
        RecruiterAccount acc = requireValidRecruiter(token);
        String email = acc.getEmail();
                List<RecruiterCandidateEntry> myCandidates = candidateRepository.findByRecruiterEmailIgnoreCaseOrderByIdDesc(email);
        List<RecruiterActivityLog> logs = activityRepository.findTop20ByRecruiterEmailIgnoreCaseOrderByIdDesc(email);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("candidatesWithNotes", myCandidates);
        payload.put("activityLogs", logs);
        payload.put("privacyGuarantee", "Confidentiality Guarantee: Recruiter notes and audit logs are strictly isolated to authorized recruiter account (" + email + ").");
        return payload;
    }

    private void logActivity(String email, String actionType, String subject, String details) {
        RecruiterActivityLog log = new RecruiterActivityLog();
        log.setRecruiterEmail(email);
        log.setActionType(actionType);
        log.setTargetSubject(subject);
        log.setDetails(details);
        log.setTimestamp(LocalDateTime.now().format(FMT));
        activityRepository.save(log);
    }

    private List<String> parseTokens(String csv) {
        List<String> list = new ArrayList<>();
        if (csv != null && !csv.isBlank()) {
            for (String s : csv.split(",")) {
                if (!s.trim().isEmpty()) list.add(s.trim());
            }
        }
        return list;
    }

    private RecruiterAccount requireValidRecruiter(String token) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Unauthorized: Missing Recruiter Session Token.");
        }
        return accountRepository.findByActiveSessionToken(token)
                .orElseThrow(() -> new RuntimeException("Unauthorized: Invalid or expired recruiter session."));
    }
}


