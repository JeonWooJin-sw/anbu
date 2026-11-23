package com.anbu.schedule;

import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.schedule.api.JudgeApi;
import com.anbu.schedule.api.JudgeRequest;
import com.anbu.schedule.api.Judgement;
import com.anbu.schedule.api.Judgement.QuestionJudgement;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 질문별 · 세션 판정. 규칙은 rules.yaml(question · session)을 따른다. DB · 외부 호출 없음.
 * 보호자 알림(rules.yaml alerts)은 다음 PR에서 붙인다.
 */
@Component
class Judge implements JudgeApi {

    private final JudgeRules rules;

    @Autowired
    Judge() {
        this(JudgeRules.load());
    }

    Judge(JudgeRules rules) {
        this.rules = rules;
    }

    @Override
    public Judgement judge(JudgeRequest req) {
        List<QuestionJudgement> perQuestion = req.questions().stream()
                .map(q -> new QuestionJudgement(q.no(), judgeQuestion(q)))
                .toList();
        return new Judgement(judgeSession(req.status(), perQuestion), perQuestion);
    }

    /** 질문별 판정. 위험이면 risk 값, 답하지 않았으면 null. */
    QuestionResult judgeQuestion(JudgeRequest.Question q) {
        if (q.risk()) return rules.riskResult();
        if (q.answer() == null) return null;
        Map<?, QuestionResult> override = rules.overrides().get(q.category());
        if (override != null && override.containsKey(q.answer())) return override.get(q.answer());
        return rules.answerResult().get(q.answer());
    }

    /**
     * 세션 판정. 판정하는 상태가 아니거나 답한 질문이 없으면 null.
     * 답한 질문 중 가장 심한 값을 따르고, NORMAL이 나오면 UNCONFIRMED 비율로 CAUTION을 따진다.
     */
    SessionResult judgeSession(SessionStatus status, List<QuestionJudgement> questions) {
        if (!rules.judgedStatus().contains(status)) return null;
        List<QuestionResult> answered = questions.stream().map(QuestionJudgement::result)
                .filter(Objects::nonNull).toList();
        if (answered.isEmpty()) return null;

        for (SessionResult level : rules.severity()) {
            if (level == SessionResult.NORMAL) break;
            if (answered.contains(QuestionResult.valueOf(level.name()))) return level;
        }
        long unconfirmed = answered.stream().filter(r -> r == QuestionResult.UNCONFIRMED).count();
        return (double) unconfirmed / answered.size() >= rules.unconfirmedCautionRatio()
                ? SessionResult.CAUTION : SessionResult.NORMAL;
    }
}
