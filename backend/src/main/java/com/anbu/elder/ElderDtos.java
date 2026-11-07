package com.anbu.elder;

import com.anbu.elder.consent.ConsentDtos.ConsentView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** 보호자 화면 G-02 ~ G-05가 주고받는 모양. 화면마다 자기 묶음만 보내면 된다. */
public final class ElderDtos {

    private ElderDtos() {}

    /** G-02 기본 정보. 이 묶음을 보내면 통째로 바뀐다(빈 칸은 지워진다). */
    public record Basic(
            @NotBlank @Size(max = 40) String displayName,
            @Min(1900) @Max(2100) Integer birthYear,
            @Size(max = 20) String relationship,
            @Pattern(regexp = "^[0-9+\\-]{7,20}$", message = "숫자와 - 만 입력하세요") String guardianContact,
            @Size(max = 500) String lifeMemo) {}

    /** G-03 질병 하나. conditionId는 catalog의 질병 ID(예: HYPERTENSION, OTHER). */
    public record ConditionInput(
            @NotBlank @Pattern(regexp = "^[A-Z0-9_]{1,40}$") String conditionId,
            @Size(max = 100) String memo) {}

    /** G-04 약 하나. */
    public record MedicationInput(
            @NotBlank @Size(max = 40) String name,
            @NotEmpty @Size(max = 6) List<@NotNull LocalTime> doseTimes) {}

    /** 등록. basic은 필수, 나머지 묶음은 나중에 PATCH로 채워도 된다. */
    public record CreateElderRequest(
            @NotNull @Valid Basic basic,
            List<@Valid ConditionInput> conditions,
            List<@Valid MedicationInput> medications,
            List<@NotNull LocalTime> checkTimes) {}

    /** 수정. 보낸 묶음만 통째로 바꾸고, null인 묶음은 그대로 둔다. 빈 배열은 '모두 지움'이다. */
    public record UpdateElderRequest(
            @NotNull Long version,
            @Valid Basic basic,
            List<@Valid ConditionInput> conditions,
            List<@Valid MedicationInput> medications,
            List<@NotNull LocalTime> checkTimes) {}

    public record MedicationView(String name, @JsonFormat(pattern = "HH:mm") List<LocalTime> doseTimes) {}

    public record ElderResponse(
            UUID id,
            Basic basic,
            String timezone,
            ElderStatus status,
            List<ConditionInput> conditions,
            List<MedicationView> medications,
            @JsonFormat(pattern = "HH:mm") List<LocalTime> checkTimes,
            List<ConsentView> consents,
            UUID activeQuestionConfigId,
            boolean configNeedsValidation,
            long version,
            Instant createdAt,
            Instant updatedAt) {}

    public record ElderSummary(UUID id, String displayName, String relationship, ElderStatus status) {}
}
