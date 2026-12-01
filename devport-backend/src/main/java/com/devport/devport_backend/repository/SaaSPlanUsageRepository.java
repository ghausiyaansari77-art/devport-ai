package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.SaaSPlanAndUsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SaaSPlanUsageRepository extends JpaRepository<SaaSPlanAndUsageRecord, Long> {
    Optional<SaaSPlanAndUsageRecord> findByGithubUsernameIgnoreCase(String githubUsername);
}
