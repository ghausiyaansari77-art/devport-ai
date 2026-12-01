
package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.LanguageAnalytics;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LanguageAnalyticsRepository extends JpaRepository<LanguageAnalytics, Long> {
    Optional<LanguageAnalytics> findByGithubUsernameIgnoreCase(String githubUsername);
}
