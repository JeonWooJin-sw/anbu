package com.anbu.account.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** 보호자 accessToken. DB에는 해시만 둔다. */
@Entity
@Table(name = "guardian_tokens")
class GuardianToken {

    @Id @Column(name = "token_hash") private String tokenHash;
    @Column(name = "guardian_id", nullable = false) private UUID guardianId;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected GuardianToken() {}

    GuardianToken(String tokenHash, UUID guardianId, Instant expiresAt, Instant createdAt) {
        this.tokenHash = tokenHash;
        this.guardianId = guardianId;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    UUID getGuardianId() { return guardianId; }
}
