package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.PortfolioBrandingAssets;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PortfolioBrandingAssetsRepository extends JpaRepository<PortfolioBrandingAssets, Long> {
    Optional<PortfolioBrandingAssets> findByGithubUsernameIgnoreCase(String githubUsername);
}
