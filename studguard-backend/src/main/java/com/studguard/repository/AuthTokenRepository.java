package com.studguard.repository;

import com.studguard.model.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
    Optional<AuthToken> findByToken(String token);
    List<AuthToken> findByStatus(AuthToken.Status status);
    List<AuthToken> findByCreatedBy(Long createdBy);
    List<AuthToken> findByStatusAndExpiresAtBefore(AuthToken.Status status, LocalDateTime date);
    boolean existsByTokenAndStatus(String token, AuthToken.Status status);
    Optional<AuthToken> findByTokenAndPurpose(String token, AuthToken.Purpose purpose);
}

