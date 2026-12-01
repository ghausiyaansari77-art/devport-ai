package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RepositoryAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RepositoryAnalysisRepository extends JpaRepository<RepositoryAnalysis, Long> {
    Optional<RepositoryAnalysis> findByGithubUsernameIgnoreCaseAndRepoNameIgnoreCase(String githubUsername, String repoName);
    List<RepositoryAnalysis> findByGithubUsernameIgnoreCase(String githubUsername);
}
