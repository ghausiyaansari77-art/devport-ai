package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.CandidateDiscoveryProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CandidateDiscoveryRepository extends JpaRepository<CandidateDiscoveryProfile, Long> {
    Optional<CandidateDiscoveryProfile> findByGithubUsernameIgnoreCase(String githubUsername);
    List<CandidateDiscoveryProfile> findByOpenToRecruitersTrueOrderByIdDesc();
}
