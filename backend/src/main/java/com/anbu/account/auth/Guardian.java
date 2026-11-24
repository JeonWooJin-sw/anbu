package com.anbu.account.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "guardians")
public class Guardian {

    @Id
    private UUID id;

    @Column(name = "login_email", nullable = false, unique = true)
    private String loginEmail;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Guardian() {}

    public Guardian(UUID id, String loginEmail, String displayName, Instant createdAt) {
        this.id = id;
        this.loginEmail = loginEmail;
        this.displayName = displayName;
        this.createdAt = createdAt;
    }

    static Guardian signUp(UUID id, String loginEmail, String passwordHash, String displayName, Instant now) {
        Guardian g = new Guardian(id, loginEmail, displayName, now);
        g.passwordHash = passwordHash;
        return g;
    }

    public UUID getId() { return id; }
    public String getDisplayName() { return displayName; }
    String getPasswordHash() { return passwordHash; }
}
