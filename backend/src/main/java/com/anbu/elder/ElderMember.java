package com.anbu.elder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** 보호자 ↔ 어르신 연결. 소유권 검사는 이 표로 한다. */
@Entity
@Table(name = "elder_members")
@IdClass(ElderMember.Key.class)
public class ElderMember {

    public record Key(UUID elderId, UUID guardianId) implements Serializable {
        public Key() { this(null, null); }
    }

    @Id @Column(name = "elder_id") private UUID elderId;
    @Id @Column(name = "guardian_id") private UUID guardianId;
    @Column(nullable = false) private String role;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected ElderMember() {}

    public static ElderMember owner(UUID elderId, UUID guardianId, Instant now) {
        ElderMember m = new ElderMember();
        m.elderId = elderId;
        m.guardianId = guardianId;
        m.role = "OWNER";
        m.createdAt = now;
        return m;
    }
}
