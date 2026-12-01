package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.PlatformUserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PlatformUserRepository extends JpaRepository<PlatformUserAccount, Long> {
    Optional<PlatformUserAccount> findByEmailIgnoreCase(String email);
    Optional<PlatformUserAccount> findByGithubUsernameIgnoreCase(String githubUsername);
    Optional<PlatformUserAccount> findByActiveSessionToken(String token);
}
