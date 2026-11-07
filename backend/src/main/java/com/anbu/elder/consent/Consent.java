package com.anbu.elder.consent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consents")
public class Consent {

    @Id private UUID id;
    @Column(name = "elder_id", nullable = false) private UUID elderId;
    @Column(name = "guardian_id") private UUID guardianId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConsentType type;

    @Column(name = "document_version", nullable = false) private String documentVersion;
    @Column(nullable = false) private String actor;
    @Column(name = "recorded_at", nullable = false) private Instant recordedAt;
    @Column(name = "revoked_at") private Instant revokedAt;

    protected Consent() {}

    public static Consent byGuardian(UUID elderId, UUID guardianId, ConsentType type, String documentVersion, Instant now) {
        Consent c = new Consent();
        c.id = UUID.randomUUID();
        c.elderId = elderId;
        c.guardianId = guardianId;
        c.type = type;
        c.documentVersion = documentVersion;
        c.actor = "GUARDIAN";
        c.recordedAt = now;
        return c;
    }

    public void revoke(Instant now) { this.revokedAt = now; }

    public ConsentType getType() { return type; }
    public String getDocumentVersion() { return documentVersion; }
    public Instant getRecordedAt() { return recordedAt; }
}
