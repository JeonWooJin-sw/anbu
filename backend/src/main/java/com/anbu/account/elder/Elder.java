package com.anbu.account.elder;

import com.anbu.common.contract.Disease;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 고령자 정보 · 안부 설정 · 기기 연결 상태 (02 §5.3 elders). */
@Entity
@Table(name = "elders")
public class Elder {

    /** 기본 질문 수: SLEEP · MEAL · PAIN · MEDICATION · MOOD · MEMORY (03 §2). */
    static final int BASE_QUESTIONS = 6;

    @Id private UUID id;
    @Column(name = "guardian_id", nullable = false) private UUID guardianId;
    @Column(name = "display_name", nullable = false) private String displayName;
    @Column(name = "call_time") private LocalTime callTime;
    @Column(name = "guardian_phone", nullable = false) private String guardianPhone;
    @Column(name = "consent_at", nullable = false) private Instant consentAt;
    @Column(name = "link_code") private String linkCode;
    @Column(name = "link_code_expires_at") private Instant linkCodeExpiresAt;
    @Column(name = "device_token_hash") private String deviceTokenHash;
    @Column(name = "linked_at") private Instant linkedAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "elder_diseases", joinColumns = @JoinColumn(name = "elder_id"))
    @OrderColumn(name = "position")
    @Enumerated(EnumType.STRING)
    @Column(name = "disease", nullable = false)
    private List<Disease> diseases = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "elder_medications", joinColumns = @JoinColumn(name = "elder_id"))
    @OrderColumn(name = "position")
    @Column(name = "name", nullable = false)
    private List<String> medications = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "custom_questions", joinColumns = @JoinColumn(name = "elder_id"))
    @OrderColumn(name = "position")
    @Column(name = "text", nullable = false)
    private List<String> customQuestions = new ArrayList<>();

    protected Elder() {}

    /** 동의를 받은 뒤에만 만든다. 등록 시점을 동의 시각으로 남긴다. */
    static Elder register(UUID id, UUID guardianId, String name, String guardianPhone,
                          List<Disease> diseases, Instant now) {
        Elder e = new Elder();
        e.id = id;
        e.guardianId = guardianId;
        e.displayName = name;
        e.guardianPhone = guardianPhone;
        e.consentAt = now;
        e.diseases.addAll(diseases);
        e.createdAt = now;
        e.updatedAt = now;
        return e;
    }

    void changeSettings(LocalTime callTime, String guardianPhone, List<Disease> diseases,
                        List<String> medications, List<String> customQuestions, Instant now) {
        this.callTime = callTime;
        if (guardianPhone != null) this.guardianPhone = guardianPhone;
        if (diseases != null) replace(this.diseases, diseases);
        if (medications != null) replace(this.medications, medications);
        replace(this.customQuestions, customQuestions);
        this.updatedAt = now;
    }

    void issueLinkCode(String code, Instant expiresAt) {
        this.linkCode = code;
        this.linkCodeExpiresAt = expiresAt;
    }

    /** 번호는 한 번 쓰면 폐기한다. 토큰은 해시만 남긴다. */
    void link(String deviceTokenHash, Instant now) {
        this.deviceTokenHash = deviceTokenHash;
        this.linkedAt = now;
        this.linkCode = null;
        this.linkCodeExpiresAt = null;
        this.updatedAt = now;
    }

    boolean isLinked() { return deviceTokenHash != null; }

    boolean hasValidLinkCode(Instant now) {
        return linkCode != null && linkCodeExpiresAt != null && linkCodeExpiresAt.isAfter(now);
    }

    int totalQuestions() { return BASE_QUESTIONS + diseases.size() + customQuestions.size(); }

    private static <T> void replace(List<T> target, List<T> next) {
        target.clear();
        target.addAll(next);
    }

    public UUID getId() { return id; }
    public UUID getGuardianId() { return guardianId; }
    public String getDisplayName() { return displayName; }
    public LocalTime getCallTime() { return callTime; }
    public String getGuardianPhone() { return guardianPhone; }
    public String getLinkCode() { return linkCode; }
    public List<Disease> getDiseases() { return List.copyOf(diseases); }
    public List<String> getMedications() { return List.copyOf(medications); }
    public List<String> getCustomQuestions() { return List.copyOf(customQuestions); }
}
