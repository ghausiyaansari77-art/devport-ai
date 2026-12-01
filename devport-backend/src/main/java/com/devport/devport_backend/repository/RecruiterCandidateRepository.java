package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RecruiterCandidateEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RecruiterCandidateRepository extends JpaRepository<RecruiterCandidateEntry, Long> {
    List<RecruiterCandidateEntry> findByRecruiterEmailIgnoreCaseOrderByIdDesc(String recruiterEmail);
    Optional<RecruiterCandidateEntry> findByRecruiterEmailIgnoreCaseAndGithubUsernameIgnoreCase(String recruiterEmail, String githubUsername);
}
