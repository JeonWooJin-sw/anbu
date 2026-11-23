package com.anbu.schedule;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.schedule.api.JudgeApi;
import com.anbu.schedule.api.JudgeRequest;
import com.anbu.schedule.api.Judgement;
import com.anbu.schedule.api.Judgement.QuestionJudgement;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * 03-spec §4.1 "질문별·세션 판정" 규칙을 그대로 옮긴 계산. DB · 외부 호출 없음.
 * 보호자 알림(R-01, R-10, R-20~22)은 rules.yaml과 함께 다음 PR에서 붙인다.
 */
@Component
class Judge implements JudgeApi {

    @Override
    public Judgement judge(JudgeRequest req) {
        List<QuestionJudgement> perQuestion = req.questions().stream()
                .map(q -> new QuestionJudgement(q.no(), judgeQuestion(q)))
                .toList();
        return new Judgement(judgeSession(req.status(), perQuestion), perQuestion);
    }

    /** 질문별 판정. 답하지 않았으면 null. */
    static QuestionResult judgeQuestion(JudgeRequest.Question q) {
        if (q.risk()) return QuestionResult.DANGER;
        AnswerClassification a = q.answer();
        if (a == null) return null;
        return switch (a) {
            // 직접 질문은 자유 문장이라 좋고 나쁨을 알 수 없어, 위험이 아니면 NORMAL (오탐 방지)
            case NEGATIVE -> q.category() == Category.CUSTOM ? QuestionResult.NORMAL : QuestionResult.CAUTION;
            case POSITIVE -> QuestionResult.NORMAL;
            case UNCONFIRMED -> QuestionResult.UNCONFIRMED;
        };
    }

    /**
     * 세션 판정. 가장 심한 값(DANGER > CAUTION > NORMAL)을 따르고,
     * 모두 NORMAL · UNCONFIRMED인데 답한 질문의 절반 이상이 UNCONFIRMED이면 CAUTION.
     * PARTIAL은 답한 질문만으로 판정한다.
     */
    static SessionResult judgeSession(SessionStatus status, List<QuestionJudgement> questions) {
        if (status != SessionStatus.COMPLETED && status != SessionStatus.PARTIAL) return null;
        List<QuestionResult> answered = questions.stream().map(QuestionJudgement::result)
                .filter(Objects::nonNull).toList();
        if (answered.isEmpty()) return null;
        if (answered.contains(QuestionResult.DANGER)) return SessionResult.DANGER;
        if (answered.contains(QuestionResult.CAUTION)) return SessionResult.CAUTION;
        long unconfirmed = answered.stream().filter(r -> r == QuestionResult.UNCONFIRMED).count();
        return unconfirmed * 2 >= answered.size() ? SessionResult.CAUTION : SessionResult.NORMAL;
    }
}
