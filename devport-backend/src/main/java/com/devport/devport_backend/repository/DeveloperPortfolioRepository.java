package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.DeveloperPortfolioSite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeveloperPortfolioRepository extends JpaRepository<DeveloperPortfolioSite, Long> {
    Optional<DeveloperPortfolioSite> findByGithubUsernameIgnoreCase(String githubUsername);
    Optional<DeveloperPortfolioSite> findByCustomSlugIgnoreCase(String customSlug);
}
