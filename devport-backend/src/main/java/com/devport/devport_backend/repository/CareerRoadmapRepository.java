package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.CareerRoadmapPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CareerRoadmapRepository extends JpaRepository<CareerRoadmapPlan, Long> {
    Optional<CareerRoadmapPlan> findByGithubUsernameIgnoreCase(String githubUsername);
}
