package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RecruiterJobRequirement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecruiterJobRepository extends JpaRepository<RecruiterJobRequirement, Long> {
    List<RecruiterJobRequirement> findByRecruiterEmailIgnoreCaseOrderByIdDesc(String recruiterEmail);
}
