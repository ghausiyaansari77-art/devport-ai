package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RepositoryQualityReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RepositoryQualityRepository extends JpaRepository<RepositoryQualityReport, Long> {
    Optional<RepositoryQualityReport> findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(String githubUsername, String repoName);
}
