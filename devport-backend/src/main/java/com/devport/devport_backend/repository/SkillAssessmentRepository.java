package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.SkillAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SkillAssessmentRepository extends JpaRepository<SkillAssessment, Long> {
    Optional<SkillAssessment> findByGithubUsernameIgnoreCase(String githubUsername);
}
