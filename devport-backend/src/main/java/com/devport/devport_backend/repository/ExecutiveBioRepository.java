package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.ExecutiveBioProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExecutiveBioRepository extends JpaRepository<ExecutiveBioProfile, Long> {
    Optional<ExecutiveBioProfile> findByGithubUsernameIgnoreCase(String githubUsername);
}
