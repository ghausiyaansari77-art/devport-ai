package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.JobMatchRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobMatchRepository extends JpaRepository<JobMatchRecord, Long> {
    List<JobMatchRecord> findByGithubUsernameIgnoreCaseOrderByIdDesc(String githubUsername);
}
