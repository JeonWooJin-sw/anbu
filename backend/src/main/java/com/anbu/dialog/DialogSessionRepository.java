package com.anbu.dialog;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DialogSessionRepository extends JpaRepository<DialogSession, UUID> {

    Optional<DialogSession> findByElderIdAndScheduledAt(UUID elderId, Instant scheduledAt);
}
