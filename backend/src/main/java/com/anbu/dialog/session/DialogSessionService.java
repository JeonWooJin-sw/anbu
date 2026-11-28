package com.anbu.dialog.session;

import com.anbu.account.api.AccountApi;
import com.anbu.account.api.ElderSettings;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DayAnswers;
import com.anbu.dialog.api.DayStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.dialog.api.SessionTrigger;
import com.anbu.dialog.record.DialogRecordRepository;
import com.anbu.dialog.storage.QuestionAudioStorage;
import com.anbu.question.api.GeneratedQuestion;
import com.anbu.question.api.QuestionGenerator;
import com.anbu.question.api.QuestionRequest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 세션 열기·상태 조회·미응답 기록·대화 기록 조회.
 * 질문 생성(LLM·TTS)과 음성 파일 저장은 트랜잭션 밖에서 하고, 세션·질문 기록만 한 트랜잭션으로 저장한다.
 */
@Service
class DialogSessionService implements DialogApi {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final AccountApi account;
    private final QuestionGenerator questionGenerator;
    private final QuestionAudioStorage audioStorage;
    private final SessionRepository sessions;
    private final DialogRecordRepository records;
    private final TransactionTemplate transaction;

    DialogSessionService(AccountApi account, QuestionGenerator questionGenerator,
            QuestionAudioStorage audioStorage, SessionRepository sessions,
            DialogRecordRepository records, TransactionTemplate transaction) {
        this.account = account;
        this.questionGenerator = questionGenerator;
        this.audioStorage = audioStorage;
        this.sessions = sessions;
        this.records = records;
        this.transaction = transaction;
    }

    @Override
    public UUID openSession(UUID elderId, Instant scheduledAt, SessionTrigger trigger) {
        Optional<UUID> existing = sessions.findId(elderId, scheduledAt);
        if (existing.isPresent()) {
            return existing.get();
        }

        ElderSettings settings = account.getElderSettings(elderId);
        List<GeneratedQuestion> questions = questionGenerator.generateQuestions(
                new QuestionRequest(settings.diseases(), settings.medications(), settings.customQuestions()));

        // 음성 파일을 기록보다 먼저 저장한다: 기록이 있으면 음성 파일도 있다
        UUID sessionId = UUID.randomUUID();
        List<String> audioKeys = new ArrayList<>();
        for (GeneratedQuestion question : questions) {
            audioKeys.add(question.audio() == null
                    ? null
                    : audioStorage.saveQuestionAudio(sessionId, question.no(), question.audio()));
        }

        LocalDate checkDate = LocalDate.ofInstant(scheduledAt, SEOUL);
        return transaction.execute(status -> {
            // 동시에 같은 세션을 연 요청이 먼저 저장했으면 그 세션을 돌려준다 (이 요청의 음성 파일은 남는다)
            if (!sessions.insertSession(sessionId, elderId, checkDate, scheduledAt, trigger, SessionStatus.WAITING)) {
                return sessions.findId(elderId, scheduledAt).orElseThrow();
            }
            for (int i = 0; i < questions.size(); i++) {
                sessions.insertQuestion(sessionId, questions.get(i), audioKeys.get(i));
            }
            return sessionId;
        });
    }

    @Override
    public SessionStatus getSessionStatus(UUID sessionId) {
        return sessions.findStatus(sessionId).orElseThrow(() -> new NoSuchElementException("session not found"));
    }

    @Override
    public boolean isSessionOf(UUID sessionId, UUID elderId) {
        return sessions.existsForElder(sessionId, elderId);
    }

    @Override
    public void markNoAnswer(UUID sessionId) {
        getSessionStatus(sessionId);
        sessions.updateStatus(sessionId, SessionStatus.WAITING, SessionStatus.NO_ANSWER);
    }

    @Override
    public List<DayAnswers> getRecentAnswers(UUID elderId, LocalDate from, LocalDate to) {
        return records.findRecentAnswers(elderId, from, to);
    }

    @Override
    public Optional<SessionRecord> getLastSessionOn(UUID elderId, LocalDate date) {
        return records.findLastSessionOn(elderId, date);
    }

    @Override
    public List<DayStatus> getDayStatuses(UUID elderId, LocalDate from, LocalDate to) {
        return records.findDayStatuses(elderId, from, to);
    }

    @Override
    public Optional<SessionRecord> getSession(UUID sessionId) {
        return records.findSession(sessionId);
    }

    @Override
    public Optional<String> getTemporaryAudioUrl(String audioKey, Duration validFor) {
        return audioStorage.temporaryUrl(audioKey, validFor);
    }
}
