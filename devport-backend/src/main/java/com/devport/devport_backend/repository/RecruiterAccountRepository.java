package com.devport.devport_backend.repository;

import com.devport.devport_backend.model.RecruiterAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RecruiterAccountRepository extends JpaRepository<RecruiterAccount, Long> {
    Optional<RecruiterAccount> findByEmailIgnoreCase(String email);
    Optional<RecruiterAccount> findByActiveSessionToken(String token);
}
