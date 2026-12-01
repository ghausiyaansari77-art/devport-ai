package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.DeveloperProgressRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DeveloperProgressRepository extends JpaRepository<DeveloperProgressRecord, Long> {
    Optional<DeveloperProgressRecord> findByGithubUsernameIgnoreCase(String githubUsername);
}
