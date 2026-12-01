package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RecruiterInquiryMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RecruiterInquiryRepository extends JpaRepository<RecruiterInquiryMessage, Long> {
    List<RecruiterInquiryMessage> findByTargetGithubUsernameIgnoreCaseOrderByIdDesc(String githubUsername);
}

