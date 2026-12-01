package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.BackgroundAiJob;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BackgroundAiJobRepository extends JpaRepository<BackgroundAiJob, Long> {
    Optional<BackgroundAiJob> findByJobUuid(String jobUuid);
    List<BackgroundAiJob> findByGithubUsernameIgnoreCaseOrderByIdDesc(String githubUsername);
}
