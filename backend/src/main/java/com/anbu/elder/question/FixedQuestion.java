package com.anbu.elder.question;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 보호자 고정 질문. 통화에는 LLM을 거치지 않고 원문 그대로 나간다 (v4 5.2). */
@Entity
@Table(name = "fixed_questions")
public class FixedQuestion {

    @Id private UUID id;
    @Column(name = "elder_id", nullable = false) private UUID elderId;
    @Column(nullable = false) private int revision;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FixedQuestionStatus status;

    @Column(nullable = false) private String text;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer_frame", nullable = false)
    private AnswerFrame answerFrame;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "notify_option_ids", nullable = false)
    private String[] notifyOptionIds = new String[0];

    @Version private Long version;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected FixedQuestion() {}

    public static FixedQuestion create(UUID elderId, String text, AnswerFrame frame, List<String> notifyOptionIds, Instant now) {
        FixedQuestion q = new FixedQuestion();
        q.id = UUID.randomUUID();
        q.elderId = elderId;
        q.revision = 1;
        q.status = FixedQuestionStatus.ACTIVE;
        q.text = text;
        q.answerFrame = frame;
        q.notifyOptionIds = notifyOptionIds.toArray(String[]::new);
        q.createdAt = now;
        q.updatedAt = now;
        return q;
    }

    /** 문장 · 틀 · 알림 보기가 바뀌면 revision을 올린다. 진행 중 통화는 이전 revision을 그대로 쓴다. */
    public void changeContent(String text, AnswerFrame frame, List<String> notifyOptionIds, Instant now) {
        boolean changed = !this.text.equals(text) || this.answerFrame != frame
                || !Arrays.asList(this.notifyOptionIds).equals(notifyOptionIds);
        if (changed) {
            this.text = text;
            this.answerFrame = frame;
            this.notifyOptionIds = notifyOptionIds.toArray(String[]::new);
            this.revision++;
            this.updatedAt = now;
        }
    }

    public void changeStatus(FixedQuestionStatus status, Instant now) {
        if (this.status != status) {
            this.status = status;
            this.updatedAt = now;
        }
    }

    public UUID getId() { return id; }
    public UUID getElderId() { return elderId; }
    public int getRevision() { return revision; }
    public FixedQuestionStatus getStatus() { return status; }
    public String getText() { return text; }
    public AnswerFrame getAnswerFrame() { return answerFrame; }
    public List<String> getNotifyOptionIds() { return List.of(notifyOptionIds); }
    public long getVersion() { return version == null ? 0 : version; }
    public Instant getCreatedAt() { return createdAt; }
}
