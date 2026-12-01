package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.CandidateJobMatchRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CandidateJobMatchRepository extends JpaRepository<CandidateJobMatchRecord, Long> {
    List<CandidateJobMatchRecord> findByJobIdOrderByMatchPercentageDesc(Long jobId);
}
