package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.CodingActivityReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CodingActivityRepository extends JpaRepository<CodingActivityReport, Long> {
    Optional<CodingActivityReport> findByGithubUsernameIgnoreCase(String githubUsername);
}

