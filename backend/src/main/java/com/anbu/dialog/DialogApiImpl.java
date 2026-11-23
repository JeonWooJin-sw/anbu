package com.anbu.dialog;

import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DayAnswers;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.dialog.api.SessionTrigger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * dialog.api 최소 구현 (BE-B가 BE-A 동의를 받고 작성, #71).
 * 세션 행을 `WAITING`으로 여는 데까지만 한다. 질문 문장 · 음성 준비와 대화 기록 조회는 BE-A 몫으로 비워 둔다.
 */
@Service
class DialogApiImpl implements DialogApi {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final DialogSessionRepository sessions;

    DialogApiImpl(DialogSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public UUID openSession(UUID elderId, Instant scheduledAt, SessionTrigger trigger) {
        Optional<DialogSession> existing = sessions.findByElderIdAndScheduledAt(elderId, scheduledAt);
        if (existing.isPresent()) {
            return existing.get().getId();
        }
        try {
            DialogSession created = sessions.saveAndFlush(new DialogSession(UUID.randomUUID(), elderId,
                    LocalDate.ofInstant(scheduledAt, SEOUL), scheduledAt, trigger));
            // TODO(BE-A): 질문 문장 생성(LLM 1회, 8초 넘으면 대체 문장)과 음성 준비, session_questions 저장
            return created.getId();
        } catch (DataIntegrityViolationException raced) {
            // 같은 시각으로 동시에 열었으면 먼저 만든 세션을 돌려준다 (unique(elder_id, scheduled_at))
            return sessions.findByElderIdAndScheduledAt(elderId, scheduledAt).orElseThrow(() -> raced).getId();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SessionStatus getSessionStatus(UUID sessionId) {
        return find(sessionId).getStatus();
    }

    @Override
    @Transactional
    public void markNoAnswer(UUID sessionId) {
        find(sessionId).markNoAnswer();
    }

    @Override
    public List<DayAnswers> getRecentAnswers(UUID elderId, LocalDate from, LocalDate to) {
        throw new UnsupportedOperationException("TODO(BE-A): 대답 저장 뒤 구현");
    }

    @Override
    public Optional<SessionRecord> getLastSessionOn(UUID elderId, LocalDate date) {
        throw new UnsupportedOperationException("TODO(BE-A): 질문 · 대답 저장 뒤 구현");
    }

    private DialogSession find(UUID sessionId) {
        return sessions.findById(sessionId).orElseThrow(() -> new NoSuchElementException("session " + sessionId));
    }
}
