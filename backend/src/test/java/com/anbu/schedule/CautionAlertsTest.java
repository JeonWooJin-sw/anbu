package com.anbu.schedule;

import static com.anbu.common.contract.AnswerClassification.NEGATIVE;
import static com.anbu.common.contract.AnswerClassification.POSITIVE;
import static com.anbu.common.contract.AnswerClassification.UNCONFIRMED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.dialog.api.DayAnswers.Answer;
import com.anbu.schedule.CautionAlerts.Due;
import com.anbu.schedule.api.JudgeRequest.Question;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 03-spec §4.1 누적 주의(R-20~22) 연속 판단과 결측일 · 반복 발송. 실제 rules.yaml을 읽어서 확인한다. */
class CautionAlertsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 25);

    private final CautionAlerts caution = new CautionAlerts(AlertRules.load());
    private final Map<LocalDate, List<Answer>> past = new HashMap<>();

    @Test
    void 이틀_연속_NEGATIVE면_알린다() {
        day(1, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE)))
                .containsExactly(new Due("R-20", Category.MEDICATION, Map.of("days", "이틀 연속")));
    }

    @Test
    void 하루짜리는_알리지_않는다() {
        day(1, a(Category.MEDICATION, POSITIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).isEmpty();
        assertThat(find(q(Category.SLEEP, NEGATIVE))).isEmpty();   // 지난 기록이 없음
    }

    @Test
    void 오늘이_NEGATIVE가_아니면_알리지_않는다() {
        day(1, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, POSITIVE))).isEmpty();
        assertThat(find(q(Category.MEDICATION, UNCONFIRMED))).isEmpty();
    }

    @Test
    void 유효하지_않은_날은_하루까지_건너뛴다() {
        day(1, a(Category.MEDICATION, UNCONFIRMED));          // 미확인
        day(2, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).hasSize(1);

        past.clear();
        day(1);                                                // 미응답 · 묻지 못함
        day(2, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).hasSize(1);

        past.clear();                                          // 세션이 없는 날
        day(2, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).hasSize(1);
    }

    @Test
    void 어제_그제가_모두_유효하지_않으면_연속이_아니다() {
        day(1, a(Category.MEDICATION, UNCONFIRMED));
        day(2);
        day(3, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).isEmpty();
    }

    @Test
    void 가장_최근의_유효한_대답만_본다() {
        day(1, a(Category.MEDICATION, POSITIVE));
        day(2, a(Category.MEDICATION, NEGATIVE));
        assertThat(find(q(Category.MEDICATION, NEGATIVE))).isEmpty();
    }

    @Test
    void 날수는_같은_방식으로_거슬러_올라가며_센다() {
        day(1, a(Category.SLEEP, NEGATIVE));
        day(2);                                                // 건너뜀
        day(3, a(Category.SLEEP, NEGATIVE));
        day(4, a(Category.SLEEP, POSITIVE));
        assertThat(find(q(Category.SLEEP, NEGATIVE)))
                .containsExactly(new Due("R-22", Category.SLEEP, Map.of("days", "3일 연속", "category", "잠")));
    }

    @Test
    void 지병은_같은_병끼리_본다() {
        day(1, a(Category.DISEASE, Disease.DIABETES, NEGATIVE), a(Category.DISEASE, Disease.HYPERTENSION, POSITIVE));
        assertThat(find(q(Category.DISEASE, Disease.HYPERTENSION, NEGATIVE))).isEmpty();
        assertThat(find(q(Category.DISEASE, Disease.DIABETES, NEGATIVE)))
                .containsExactly(new Due("R-21", Category.DISEASE, Map.of("days", "이틀 연속")));
    }

    @Test
    void 직접_질문은_알리지_않는다() {
        day(1, a(Category.CUSTOM, NEGATIVE));
        assertThat(find(q(Category.CUSTOM, NEGATIVE))).isEmpty();
    }

    @Test
    void 카테고리마다_따로_질문_순서대로() {
        day(1, a(Category.PAIN, NEGATIVE), a(Category.MEAL, NEGATIVE));
        assertThat(find(q(Category.MEAL, NEGATIVE), q(Category.PAIN, NEGATIVE)))
                .extracting(Due::rule, Due::category)
                .containsExactly(
                        tuple("R-22", Category.MEAL),
                        tuple("R-21", Category.PAIN));
    }

    // ---- 도우미 ----

    private List<Due> find(Question... today) {
        return caution.find(TODAY, List.of(today), date -> past.getOrDefault(date, List.of()));
    }

    private void day(int daysAgo, Answer... answers) {
        past.put(TODAY.minusDays(daysAgo), List.of(answers));
    }

    private static Answer a(Category category, AnswerClassification answer) {
        return new Answer(category, null, answer);
    }

    private static Answer a(Category category, Disease disease, AnswerClassification answer) {
        return new Answer(category, disease, answer);
    }

    private static Question q(Category category, AnswerClassification answer) {
        return new Question(1, category, null, answer, null, false);
    }

    private static Question q(Category category, Disease disease, AnswerClassification answer) {
        return new Question(1, category, disease, answer, null, false);
    }
}
