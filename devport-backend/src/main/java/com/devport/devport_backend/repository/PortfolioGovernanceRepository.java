package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.PortfolioGovernanceProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PortfolioGovernanceRepository extends JpaRepository<PortfolioGovernanceProfile, Long> {
    Optional<PortfolioGovernanceProfile> findByGithubUsernameIgnoreCase(String githubUsername);
    List<PortfolioGovernanceProfile> findByAllowSearchIndexingTrue();
}

