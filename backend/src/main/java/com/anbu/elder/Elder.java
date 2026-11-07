package com.anbu.elder;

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
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.OptimisticLock;

@Entity
@Table(name = "elders")
public class Elder {

    @Id private UUID id;
    @Column(name = "display_name", nullable = false) private String displayName;
    @Column(name = "birth_year") private Integer birthYear;
    private String relationship;
    @Column(name = "guardian_contact") private String guardianContact;
    @Column(name = "life_memo") private String lifeMemo;
    @Column(nullable = false) private String timezone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ElderStatus status;

    /** 질문 구성을 확정해도 보호자 화면의 수정 버전이 바뀌지 않게 낙관적 잠금에서 뺀다. */
    @OptimisticLock(excluded = true)
    @Column(name = "active_question_config_id")
    private UUID activeQuestionConfigId;

    @Version private Long version;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    // 하위 목록 변경으로는 version을 따로 올리지 않는다. 수정 때마다 updatedAt이 바뀌어 한 번만 오른다
    @OptimisticLock(excluded = true)
    @ElementCollection
    @CollectionTable(name = "elder_conditions", joinColumns = @JoinColumn(name = "elder_id"))
    private List<ElderCondition> conditions = new ArrayList<>();

    @OptimisticLock(excluded = true)
    @ElementCollection
    @CollectionTable(name = "elder_medications", joinColumns = @JoinColumn(name = "elder_id"))
    @OrderColumn(name = "position")
    private List<ElderMedication> medications = new ArrayList<>();

    @OptimisticLock(excluded = true)
    @ElementCollection
    @CollectionTable(name = "elder_check_times", joinColumns = @JoinColumn(name = "elder_id"))
    @OrderColumn(name = "position")
    @Column(name = "local_time", nullable = false)
    private List<LocalTime> checkTimes = new ArrayList<>();

    protected Elder() {}

    public static Elder create(UUID id, String displayName, String timezone, Instant now) {
        Elder e = new Elder();
        e.id = id;
        e.displayName = displayName;
        e.timezone = timezone;
        e.status = ElderStatus.SETUP;
        e.createdAt = now;
        e.updatedAt = now;
        return e;
    }

    public void changeBasic(String displayName, Integer birthYear, String relationship,
                            String guardianContact, String lifeMemo) {
        this.displayName = displayName;
        this.birthYear = birthYear;
        this.relationship = relationship;
        this.guardianContact = guardianContact;
        this.lifeMemo = lifeMemo;
    }

    public void replaceConditions(List<ElderCondition> next) {
        conditions.clear();
        conditions.addAll(next);
    }

    public void replaceMedications(List<ElderMedication> next) {
        medications.clear();
        medications.addAll(next);
    }

    public void replaceCheckTimes(List<LocalTime> next) {
        checkTimes.clear();
        checkTimes.addAll(next);
    }

    public void touch(Instant now) { this.updatedAt = now; }
    public void activateConfig(UUID configId) { this.activeQuestionConfigId = configId; }

    public UUID getId() { return id; }
    public String getDisplayName() { return displayName; }
    public Integer getBirthYear() { return birthYear; }
    public String getRelationship() { return relationship; }
    public String getGuardianContact() { return guardianContact; }
    public String getLifeMemo() { return lifeMemo; }
    public String getTimezone() { return timezone; }
    public ElderStatus getStatus() { return status; }
    public UUID getActiveQuestionConfigId() { return activeQuestionConfigId; }
    public long getVersion() { return version == null ? 0 : version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<ElderCondition> getConditions() { return List.copyOf(conditions); }
    public List<ElderMedication> getMedications() { return List.copyOf(medications); }
    public List<LocalTime> getCheckTimes() { return List.copyOf(checkTimes); }
}
