package com.anbu.account.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface GuardianTokenRepository extends JpaRepository<GuardianToken, String> {

    Optional<GuardianToken> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}
