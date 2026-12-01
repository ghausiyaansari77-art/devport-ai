package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.DeveloperResume;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeveloperResumeRepository extends JpaRepository<DeveloperResume, Long> {
    Optional<DeveloperResume> findByGithubUsernameIgnoreCase(String githubUsername);
}

