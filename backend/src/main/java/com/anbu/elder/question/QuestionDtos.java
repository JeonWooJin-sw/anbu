package com.anbu.elder.question;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class QuestionDtos {

    private QuestionDtos() {}

    // ---- 고정 질문 (G-07) ----

    public record CreateFixedQuestionRequest(
            @NotBlank String text,
            @NotNull AnswerFrame answerFrame,
            List<@NotBlank String> notifyOptionIds) {}

    /** null인 칸은 그대로 둔다. active=false면 잠시 빼 두기(삭제 아님). */
    public record UpdateFixedQuestionRequest(
            @NotNull Long version,
            String text,
            AnswerFrame answerFrame,
            List<@NotBlank String> notifyOptionIds,
            Boolean active) {}

    public record FixedQuestionView(
            UUID id, int revision, FixedQuestionStatus status, String text,
            AnswerFrame answerFrame, List<String> optionIds, List<String> notifyOptionIds,
            long version, Instant createdAt) {}

    // ---- 질문 구성 (G-05 · G-07 미리보기, 연결점 2) ----

    public enum RequirementType { BASE, DISEASE, CUSTOM }

    /**
     * 통화마다 꼭 물어야 하는 질문 하나 (v4 3.2 planJson).
     * requirementId: BASE:SLEEP · DISEASE:{conditionId} · CUSTOM:{fixedQuestionId}:{revision}
     */
    public record Requirement(
            String requirementId, RequirementType type, Category category,
            String conditionId, UUID fixedQuestionId, Integer fixedRevision,
            String text, AnswerFrame answerFrame) {}

    /** question_configs.config_json에 그대로 저장하는 모양. 같으면 같은 구성이다. */
    public record ConfigSnapshot(List<Requirement> requirements, @JsonFormat(pattern = "HH:mm") List<LocalTime> checkTimes,
                                 int expectedMainCount) {}

    public record ActiveConfig(UUID configId, int version, QuestionConfigStatus status, Instant validatedAt,
                               ConfigSnapshot config) {}

    /**
     * GET 응답. preview는 지금 설정으로 계산한 구성, active는 마지막으로 확정한 구성이다.
     * needsValidation이 true면 보호자 화면에서 '구성 확정'(PUT)을 눌러야 다음 통화에 반영된다.
     */
    public record QuestionConfigResponse(ConfigSnapshot preview, ActiveConfig active,
                                         boolean needsValidation, List<String> warnings) {}
}
