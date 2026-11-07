package com.anbu.elder.consent;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentRepository extends JpaRepository<Consent, UUID> {

    List<Consent> findByElderIdAndRevokedAtIsNullOrderByRecordedAt(UUID elderId);

    List<Consent> findByElderIdAndTypeAndRevokedAtIsNull(UUID elderId, ConsentType type);
}
