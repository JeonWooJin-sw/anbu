package com.anbu.dialog;

import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.SessionTrigger;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** `sessions` 한 행 (02 §5.3). 지금은 세션을 열고 상태를 바꾸는 데 필요한 열만 다룬다. */
@Entity
@Table(name = "sessions")
class DialogSession {

    @Id private UUID id;
    @Column(name = "elder_id", nullable = false) private UUID elderId;
    @Column(name = "check_date", nullable = false) private LocalDate checkDate;
    @Column(name = "scheduled_at", nullable = false) private Instant scheduledAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private SessionTrigger trigger;
    @Enumerated(EnumType.STRING) @Column(nullable = false) private SessionStatus status;

    protected DialogSession() {}

    DialogSession(UUID id, UUID elderId, LocalDate checkDate, Instant scheduledAt, SessionTrigger trigger) {
        this.id = id;
        this.elderId = elderId;
        this.checkDate = checkDate;
        this.scheduledAt = scheduledAt;
        this.trigger = trigger;
        this.status = SessionStatus.WAITING;
    }

    UUID getId() { return id; }
    SessionStatus getStatus() { return status; }

    /** 아직 통화를 시작하지 않은 세션만 미응답으로 바꾼다. */
    void markNoAnswer() {
        if (status == SessionStatus.WAITING) {
            status = SessionStatus.NO_ANSWER;
        }
    }
}
