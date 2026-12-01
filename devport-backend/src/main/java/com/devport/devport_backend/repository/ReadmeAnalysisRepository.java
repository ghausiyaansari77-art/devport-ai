package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.ReadmeAnalysisReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ReadmeAnalysisRepository extends JpaRepository<ReadmeAnalysisReport, Long> {
    Optional<ReadmeAnalysisReport> findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(String githubUsername, String repoName);
}
