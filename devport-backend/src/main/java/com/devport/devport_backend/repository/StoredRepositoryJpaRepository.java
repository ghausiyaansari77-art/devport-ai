package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.StoredRepositoryRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StoredRepositoryJpaRepository extends JpaRepository<StoredRepositoryRecord, Long> {
    List<StoredRepositoryRecord> findByGithubUsernameIgnoreCase(String githubUsername);
}
