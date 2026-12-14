package com.studymate.repository;

import com.studymate.model.AccountToken;
import com.studymate.model.AccountTokenPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, Long> {
    Optional<AccountToken> findByTokenHashAndPurposeAndExpiresAtAfter(String tokenHash,
        AccountTokenPurpose purpose, LocalDateTime now);
    void deleteAllByUser_IdAndPurpose(Long userId, AccountTokenPurpose purpose);
    void deleteAllByExpiresAtBefore(LocalDateTime now);
}
