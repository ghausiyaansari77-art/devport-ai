package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RecruiterActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecruiterActivityRepository extends JpaRepository<RecruiterActivityLog, Long> {
    List<RecruiterActivityLog> findTop20ByRecruiterEmailIgnoreCaseOrderByIdDesc(String recruiterEmail);
}

