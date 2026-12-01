package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.StrengthWeaknessReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StrengthWeaknessRepository extends JpaRepository<StrengthWeaknessReport, Long> {
    Optional<StrengthWeaknessReport> findByGithubUsernameIgnoreCase(String githubUsername);
}
