package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.PlatformNotificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlatformNotificationRepository extends JpaRepository<PlatformNotificationRecord, Long> {
    List<PlatformNotificationRecord> findByGithubUsernameIgnoreCaseOrderByIdDesc(String githubUsername);
}
