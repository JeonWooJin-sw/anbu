package com.anbu.schedule;

import static com.anbu.common.contract.AnswerClassification.NEGATIVE;
import static com.anbu.common.contract.AnswerClassification.POSITIVE;
import static com.anbu.common.contract.AnswerClassification.UNCONFIRMED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.anbu.schedule.api.JudgeRequest;
import com.anbu.schedule.api.JudgeRequest.Question;
import com.anbu.schedule.api.Judgement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/** 03-spec §4.1 질문별 · 세션 판정. 실제 rules.yaml을 읽어서 확인한다. */
@SuppressWarnings("unchecked")
class JudgeTest {

    private final Judge judge = new Judge();

    // ---- 질문별 판정 ----

    @Test
    void 질문별_판정_대응표() {
        assertThat(result(q(1, Category.PAIN, NEGATIVE, true))).isEqualTo(QuestionResult.DANGER);
        assertThat(result(q(1, Category.PAIN, POSITIVE, true))).isEqualTo(QuestionResult.DANGER);   // 위험이 우선
        assertThat(result(q(1, Category.PAIN, null, true))).isEqualTo(QuestionResult.DANGER);       // 분류 실패해도 위험이면 위험
        assertThat(result(q(1, Category.PAIN, NEGATIVE, false))).isEqualTo(QuestionResult.CAUTION);
        assertThat(result(q(1, Category.SLEEP, POSITIVE, false))).isEqualTo(QuestionResult.NORMAL);
        assertThat(result(q(1, Category.MOOD, UNCONFIRMED, false))).isEqualTo(QuestionResult.UNCONFIRMED);
        assertThat(result(q(1, Category.MEAL, null, false))).isNull();                             // 아직 안 답함
    }

    @Test
    void 직접_질문은_부정이어도_위험이_아니면_NORMAL() {
        assertThat(result(q(7, Category.CUSTOM, NEGATIVE, false))).isEqualTo(QuestionResult.NORMAL);
        assertThat(result(q(7, Category.CUSTOM, NEGATIVE, true))).isEqualTo(QuestionResult.DANGER);
        assertThat(result(q(7, Category.CUSTOM, UNCONFIRMED, false))).isEqualTo(QuestionResult.UNCONFIRMED);
    }

    @Test
    void 질병_맞춤_질문도_부정이면_CAUTION() {
        Question disease = new Question(7, Category.DISEASE, Disease.HYPERTENSION, NEGATIVE, null, false);
        assertThat(result(disease)).isEqualTo(QuestionResult.CAUTION);
    }

    // ---- 세션 판정 ----

    @Test
    void 가장_심한_값을_따른다() {
        assertThat(session(SessionStatus.COMPLETED, POSITIVE, NEGATIVE, POSITIVE)).isEqualTo(SessionResult.CAUTION);
        assertThat(sessionOf(SessionStatus.COMPLETED,
                q(1, Category.SLEEP, NEGATIVE, false), q(2, Category.PAIN, NEGATIVE, true)))
                .isEqualTo(SessionResult.DANGER);
        assertThat(session(SessionStatus.COMPLETED, POSITIVE, POSITIVE, POSITIVE)).isEqualTo(SessionResult.NORMAL);
    }

    @Test
    void 답한_질문의_절반_이상이_미확인이면_CAUTION() {
        assertThat(session(SessionStatus.COMPLETED, POSITIVE, UNCONFIRMED)).isEqualTo(SessionResult.CAUTION);      // 1/2
        assertThat(session(SessionStatus.COMPLETED, POSITIVE, POSITIVE, UNCONFIRMED)).isEqualTo(SessionResult.NORMAL); // 1/3
        assertThat(session(SessionStatus.COMPLETED, UNCONFIRMED, UNCONFIRMED)).isEqualTo(SessionResult.CAUTION);
    }

    @Test
    void 응답이_모호한_AMBIGUOUS는_세션_CAUTION_비율에서_제외하고_인식_실패_UNRECOGNIZED만_포함한다() {
        // 2개 모두 AMBIGUOUS → NORMAL (성실한 중립 대답으로 인한 오경보 방지)
        assertThat(sessionOf(SessionStatus.COMPLETED,
                new Question(1, Category.SLEEP, null, UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, false),
                new Question(2, Category.MOOD, null, UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, false)))
                .isEqualTo(SessionResult.NORMAL);

        // 1개 UNRECOGNIZED + 1개 AMBIGUOUS → UNRECOGNIZED 비율 1/2 (0.5) → CAUTION
        assertThat(sessionOf(SessionStatus.COMPLETED,
                new Question(1, Category.SLEEP, null, UNCONFIRMED, UnconfirmedReason.UNRECOGNIZED, false),
                new Question(2, Category.MOOD, null, UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, false)))
                .isEqualTo(SessionResult.CAUTION);

        // 1개 UNRECOGNIZED + 2개 AMBIGUOUS → UNRECOGNIZED 비율 1/3 → NORMAL
        assertThat(sessionOf(SessionStatus.COMPLETED,
                new Question(1, Category.SLEEP, null, UNCONFIRMED, UnconfirmedReason.UNRECOGNIZED, false),
                new Question(2, Category.MEAL, null, UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, false),
                new Question(3, Category.MOOD, null, UNCONFIRMED, UnconfirmedReason.AMBIGUOUS, false)))
                .isEqualTo(SessionResult.NORMAL);
    }

    @Test
    void PARTIAL은_답한_질문만으로_판정한다() {
        // 6개 중 2개만 답함: 답한 것 기준 1/2 미확인 → CAUTION (전체 기준이면 1/6)
        assertThat(session(SessionStatus.PARTIAL, POSITIVE, UNCONFIRMED, null, null, null, null))
                .isEqualTo(SessionResult.CAUTION);
        assertThat(session(SessionStatus.PARTIAL, POSITIVE, POSITIVE, null, null, null, null))
                .isEqualTo(SessionResult.NORMAL);
        assertThat(session(SessionStatus.PARTIAL, null, null, null)).isNull();          // 하나도 안 답함
    }

    @Test
    void 진행_전_중_미응답이면_세션_판정은_null이지만_질문별_판정은_나온다() {
        assertThat(session(SessionStatus.WAITING, null, null)).isNull();
        assertThat(session(SessionStatus.NO_ANSWER, null, null)).isNull();

        // 통화 중 위험 발언 즉시 호출 (R-01): 세션은 null, 그 질문은 DANGER
        Judgement j = judge.judge(request(SessionStatus.IN_PROGRESS,
                List.of(q(1, Category.SLEEP, POSITIVE, false), q(2, Category.PAIN, NEGATIVE, true), q(3, Category.MEAL, null, false))));
        assertThat(j.sessionResult()).isNull();
        assertThat(j.questions()).extracting(Judgement.QuestionJudgement::result)
                .containsExactly(QuestionResult.NORMAL, QuestionResult.DANGER, null);
    }

    @Test
    void 결과는_입력_순서와_번호를_그대로_유지한다() {
        Judgement j = judge.judge(request(SessionStatus.COMPLETED,
                List.of(q(3, Category.PAIN, NEGATIVE, false), q(1, Category.SLEEP, POSITIVE, false))));
        assertThat(j.questions()).extracting(Judgement.QuestionJudgement::no).containsExactly(3, 1);
    }

    // ---- rules.yaml 읽기 ----

    @Test
    void 규칙표에_없는_값이나_빠진_항목이_있으면_기동을_멈춘다() {
        Map<String, Object> good = new Yaml().load(getClass().getResourceAsStream(JudgeRules.RESOURCE));

        Map<String, Object> typo = copy(good);
        ((Map<String, Object>) ((Map<String, Object>) typo.get("question")).get("answer")).put("NEGATIVE", "WARNING");
        assertThatThrownBy(() -> JudgeRules.parse(typo)).isInstanceOf(IllegalArgumentException.class);

        Map<String, Object> missing = copy(good);
        ((Map<String, Object>) missing.get("session")).remove("unconfirmed_caution_ratio");
        assertThatThrownBy(() -> JudgeRules.parse(missing)).hasMessageContaining("unconfirmed_caution_ratio");

        Map<String, Object> partial = copy(good);
        ((Map<String, Object>) ((Map<String, Object>) partial.get("question")).get("answer")).remove("UNCONFIRMED");
        assertThatThrownBy(() -> JudgeRules.parse(partial)).hasMessageContaining("every AnswerClassification");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> copy(Map<String, Object> m) {
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        m.forEach((k, v) -> out.put(k, v instanceof Map<?, ?> sub ? copy((Map<String, Object>) sub) : v));
        return out;
    }

    // ---- 도우미 ----

    private QuestionResult result(Question q) {
        return judge.judge(request(SessionStatus.COMPLETED, List.of(q))).questions().getFirst().result();
    }

    private SessionResult session(SessionStatus status, AnswerClassification... answers) {
        List<Question> qs = new ArrayList<>();
        for (int i = 0; i < answers.length; i++) qs.add(q(i + 1, Category.values()[i % 6], answers[i], false));
        return judge.judge(request(status, qs)).sessionResult();
    }

    private SessionResult sessionOf(SessionStatus status, Question... qs) {
        return judge.judge(request(status, List.of(qs))).sessionResult();
    }

    private static Question q(int no, Category category, AnswerClassification answer, boolean risk) {
        return new Question(no, category, null, answer, null, risk);
    }

    private static JudgeRequest request(SessionStatus status, List<Question> questions) {
        return new JudgeRequest(UUID.randomUUID(), UUID.randomUUID(), LocalDate.of(2026, 11, 23), status, questions);
    }
}
