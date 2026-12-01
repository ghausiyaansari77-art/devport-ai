package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.AiAnalysisReportRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiAnalysisReportRepository extends JpaRepository<AiAnalysisReportRecord, Long> {
    List<AiAnalysisReportRecord> findByGithubUsernameIgnoreCaseOrderByIdDesc(String githubUsername);
}
