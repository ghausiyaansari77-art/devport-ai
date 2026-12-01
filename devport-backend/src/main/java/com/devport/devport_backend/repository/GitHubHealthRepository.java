package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.GitHubHealthReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GitHubHealthRepository extends JpaRepository<GitHubHealthReport, Long> {
    Optional<GitHubHealthReport> findByGithubUsernameIgnoreCase(String githubUsername);
}
