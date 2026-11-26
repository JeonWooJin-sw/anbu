package com.anbu.schedule;

import com.anbu.dialog.api.DayAnswers;
import com.anbu.dialog.api.DialogApi;
import com.anbu.schedule.api.JudgeApi;
import com.anbu.schedule.api.JudgeRequest;
import com.anbu.schedule.api.Judgement;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 판정과 보호자 알림 (03 §4.1 `judge`). 판정은 {@link Judge} 그대로 돌려주고, 그 뒤 위험(R-01)과 누적 주의(R-20~22)를 보낸다.
 * 음성 대화가 DB 트랜잭션 밖에서 부르고, 이 클래스도 트랜잭션을 잡지 않는다.
 * 알림이 실패해도 판정 결과는 그대로 돌려준다 (통화 종료 · 판정 저장을 막지 않게).
 */
@Component
class JudgeService implements JudgeApi {

    private static final Logger log = LoggerFactory.getLogger(JudgeService.class);
    private static final String RISK_RULE = "R-01";

    private final Judge judge;
    private final GuardianAlerts alerts;
    private final DialogApi dialog;
    private final AlertRules rules;
    private final CautionAlerts caution;

    JudgeService(Judge judge, GuardianAlerts alerts, DialogApi dialog) {
        this.judge = judge;
        this.alerts = alerts;
        this.dialog = dialog;
        this.rules = AlertRules.load();
        this.caution = new CautionAlerts(rules);
    }

    @Override
    public Judgement judge(JudgeRequest req) {
        Judgement judgement = judge.judge(req);
        try {
            sendAlerts(req, judgement);
        } catch (RuntimeException e) {
            log.warn("guardian alert failed: session={}", req.sessionId(), e);
        }
        return judgement;
    }

    private void sendAlerts(JudgeRequest req, Judgement judgement) {
        if (req.questions().stream().anyMatch(JudgeRequest.Question::risk)) {
            alerts.send(RISK_RULE, null, req.elderId(), req.sessionId(), req.checkDate(), Map.of());
        }
        // 누적 주의는 통화가 끝나 세션을 판정한 때만 본다 (판정하지 않는 상태거나 답한 질문이 없으면 null)
        if (judgement.sessionResult() == null) return;
        for (CautionAlerts.Due due : caution.find(req.checkDate(), req.questions(), history(req.elderId()))) {
            alerts.send(due.rule(), due.category(), req.elderId(), req.sessionId(), req.checkDate(), due.values());
        }
    }

    /** 지난 날의 대답. 처음 묻는 날부터 건너뛸 수 있는 일수만큼 한 번에 읽어 두고 다시 쓴다. */
    private CautionAlerts.History history(UUID elderId) {
        Map<LocalDate, List<DayAnswers.Answer>> loaded = new HashMap<>();
        int chunk = rules.consecutive().maxSkippedDays() + 1;
        return date -> {
            if (!loaded.containsKey(date)) {
                LocalDate from = date.minusDays(chunk - 1);
                for (LocalDate d = from; !d.isAfter(date); d = d.plusDays(1)) loaded.putIfAbsent(d, List.of());
                for (DayAnswers day : dialog.getRecentAnswers(elderId, from, date)) loaded.put(day.date(), day.answers());
            }
            return loaded.get(date);
        };
    }
}
