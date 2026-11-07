package com.anbu.elder.question;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 확정된 질문 구성 한 버전. config_json에 통화 계획이 가져갈 요구사항 목록을 스냅샷으로 둔다. */
@Entity
@Table(name = "question_configs")
public class QuestionConfig {

    @Id private UUID id;
    @Column(name = "elder_id", nullable = false) private UUID elderId;
    @Column(nullable = false) private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionConfigStatus status;

    @Column(name = "observation_version") private Integer observationVersion;
    @Column(name = "answer_frame_version") private Integer answerFrameVersion;
    @Column(name = "condition_rule_version") private Integer conditionRuleVersion;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config_json", nullable = false)
    private String configJson;

    @Column(name = "validated_at") private Instant validatedAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;

    protected QuestionConfig() {}

    public static QuestionConfig active(UUID elderId, int version, String configJson, Instant now) {
        QuestionConfig c = new QuestionConfig();
        c.id = UUID.randomUUID();
        c.elderId = elderId;
        c.version = version;
        c.status = QuestionConfigStatus.ACTIVE;
        c.configJson = configJson;
        c.validatedAt = now;
        c.createdAt = now;
        return c;
    }

    public void archive() { this.status = QuestionConfigStatus.ARCHIVED; }

    public UUID getId() { return id; }
    public int getVersion() { return version; }
    public QuestionConfigStatus getStatus() { return status; }
    public String getConfigJson() { return configJson; }
    public Instant getValidatedAt() { return validatedAt; }
}
