package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.PortfolioAnalyticsRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PortfolioAnalyticsRepository extends JpaRepository<PortfolioAnalyticsRecord, Long> {
    Optional<PortfolioAnalyticsRecord> findByGithubUsernameIgnoreCase(String githubUsername);
}
