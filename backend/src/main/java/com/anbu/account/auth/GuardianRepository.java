package com.anbu.account.auth;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GuardianRepository extends JpaRepository<Guardian, UUID> {

    Optional<Guardian> findByLoginEmail(String loginEmail);

    boolean existsByLoginEmail(String loginEmail);
}
