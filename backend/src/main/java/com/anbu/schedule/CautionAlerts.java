package com.anbu.schedule;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.dialog.api.DayAnswers;
import com.anbu.schedule.api.JudgeRequest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 누적 주의 알림(R-20~22) 찾기 (03 §4.1 연속 판단과 결측일 · 반복 발송). DB · 외부 호출 없음.
 * 지난 날의 대답은 넘겨받은 {@link History}로 읽는다.
 */
final class CautionAlerts {

    /** 그날(Asia/Seoul) 마지막 세션의 대답. 세션이 없거나 미응답인 날은 빈 목록. */
    interface History {
        List<DayAnswers.Answer> on(LocalDate date);
    }

    /** 보낼 알림. {@code values}는 문구 자리표시 값({days} · {category}). */
    record Due(String rule, Category category, Map<String, String> values) {}

    /** 같은 질문으로 보는 단위. DISEASE는 같은 지병끼리 본다. */
    private record Key(Category category, Disease disease) {
        static Key of(Category category, Disease disease) {
            return new Key(category, category == Category.DISEASE ? disease : null);
        }
    }

    private final AlertRules rules;

    CautionAlerts(AlertRules rules) {
        this.rules = rules;
    }

    /** 오늘 NEGATIVE인 질문마다 연속 날수를 세어, 규칙의 연속 날수 이상이면 보낼 알림으로 돌려준다. 질문 순서대로. */
    List<Due> find(LocalDate today, List<JudgeRequest.Question> questions, History history) {
        Set<Key> negativeToday = new LinkedHashSet<>();
        for (JudgeRequest.Question q : questions) {
            if (q.answer() == AnswerClassification.NEGATIVE) negativeToday.add(Key.of(q.category(), q.disease()));
        }
        List<Due> due = new ArrayList<>();
        for (Key key : negativeToday) {
            List<AlertRules.Alert> matching = rules.alerts().values().stream()
                    .filter(a -> a.categories().contains(key.category())).toList();
            if (matching.isEmpty()) continue;
            int days = streak(key, today, history);
            for (AlertRules.Alert alert : matching) {
                if (days < alert.consecutiveDays()) continue;
                Map<String, String> values = new HashMap<>();
                values.put("days", rules.consecutive().daysText(days));
                String name = alert.categoryNames().get(key.category());
                if (name != null) values.put("category", name);
                due.add(new Due(alert.id(), key.category(), Map.copyOf(values)));
            }
        }
        return due;
    }

    /**
     * 오늘부터 거슬러 올라가며 이어진 NEGATIVE 날 수 (오늘 포함, 오늘은 NEGATIVE).
     * 앞 날의 가장 최근 유효한 대답(POSITIVE · NEGATIVE)을 찾고, 유효하지 않은 날은 max_skipped_days까지 건너뛴다.
     */
    private int streak(Key key, LocalDate today, History history) {
        int days = 1;
        LocalDate current = today;
        while (true) {
            LocalDate previous = null;
            AnswerClassification answer = null;
            for (int back = 1; back <= rules.consecutive().maxSkippedDays() + 1; back++) {
                LocalDate date = current.minusDays(back);
                answer = answerOn(history.on(date), key);
                if (answer == AnswerClassification.POSITIVE || answer == AnswerClassification.NEGATIVE) {
                    previous = date;
                    break;
                }
            }
            if (previous == null || answer != AnswerClassification.NEGATIVE) return days;
            days++;
            current = previous;
        }
    }

    private static AnswerClassification answerOn(List<DayAnswers.Answer> answers, Key key) {
        for (DayAnswers.Answer a : answers) {
            if (Key.of(a.category(), a.disease()).equals(key)) return a.answer();
        }
        return null;
    }
}
