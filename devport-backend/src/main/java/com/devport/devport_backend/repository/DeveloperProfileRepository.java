package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.DeveloperProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeveloperProfileRepository extends JpaRepository<DeveloperProfile, Long> {
    Optional<DeveloperProfile> findByGithubUsernameIgnoreCase(String githubUsername);
}
