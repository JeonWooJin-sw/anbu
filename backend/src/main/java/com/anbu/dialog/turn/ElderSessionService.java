package com.anbu.dialog.turn;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.AnswerAnalysis;
import com.anbu.aiadapter.api.TtsProvider;
import com.anbu.analysis.api.AnswerAnalyzer;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.NextAction;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import com.anbu.dialog.api.IdleCallApi;
import com.anbu.dialog.storage.QuestionAudioStorage;
import com.anbu.dialog.turn.ElderSessionDtos.CurrentSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.EndSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.NoticePayload;
import com.anbu.dialog.turn.ElderSessionDtos.QuestionPayload;
import com.anbu.dialog.turn.ElderSessionDtos.StartSessionResponse;
import com.anbu.dialog.turn.ElderSessionDtos.SubmitAnswerResponse;
import com.anbu.dialog.turn.TurnRepository.AnswerRow;
import com.anbu.dialog.turn.TurnRepository.QuestionRow;
import com.anbu.dialog.turn.TurnRepository.SessionRow;
import com.anbu.question.api.SystemAudio;
import com.anbu.schedule.api.CallWatchApi;
import com.anbu.schedule.api.JudgeApi;
import com.anbu.schedule.api.JudgeRequest;
import com.anbu.schedule.api.Judgement;
import com.anbu.schedule.api.PostponeApi;
import com.anbu.summary.api.SummaryApi;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/**
 * 고령자 음성 대화 진행 (03-spec §5.1~5.3).
 * 외부 AI(분석 · TTS)와 파일 저장은 항상 DB 트랜잭션 밖에서 부른다.
 */
@Service
class ElderSessionService implements IdleCallApi {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final double SPEAKING_RATE = 0.85;

    /** @param text 질문 문장 (대체 문장으로 바뀌었으면 바뀐 문장) @param audioKey 새로 저장한 음성 키. 바뀐 게 없으면 null */
    private record PreparedAudio(String text, byte[] bytes, String audioKey, boolean replacedWithFallback) {
    }

    private final TurnRepository repo;
    private final QuestionAudioStorage audioStorage;
    private final AnswerAnalyzer answerAnalyzer;
    private final TtsProvider tts;
    private final SystemAudio systemAudio;
    private final JudgeApi judgeApi;
    private final SummaryApi summaryApi;
    private final PostponeApi postponeApi;
    private final CallWatchApi callWatch;
    private final TransactionTemplate transaction;
    private final Clock clock;

    ElderSessionService(TurnRepository repo, QuestionAudioStorage audioStorage, AnswerAnalyzer answerAnalyzer,
                        TtsProvider tts, SystemAudio systemAudio, JudgeApi judgeApi, SummaryApi summaryApi,
                        PostponeApi postponeApi, CallWatchApi callWatch, TransactionTemplate transaction,
                        Clock clock) {
        this.repo = repo;
        this.audioStorage = audioStorage;
        this.answerAnalyzer = answerAnalyzer;
        this.tts = tts;
        this.systemAudio = systemAudio;
        this.judgeApi = judgeApi;
        this.summaryApi = summaryApi;
        this.postponeApi = postponeApi;
        this.callWatch = callWatch;
        this.transaction = transaction;
        this.clock = clock;
    }

    CurrentSessionResponse getCurrentSession(UUID elderId) {
        LocalDate today = LocalDate.ofInstant(clock.instant(), SEOUL);
        return repo.findCurrentSession(elderId, today)
                .map(s -> new CurrentSessionResponse(s.id(), s.status(), s.scheduledAt(), canPostpone(s)))
                .orElseGet(() -> new CurrentSessionResponse(null, null, null, false));
    }

    /** 나중에 받기는 통화 시작 전(WAITING)에 세션당 1회만 된다 (03 §4.2) */
    private boolean canPostpone(SessionRow session) {
        return session.status() == SessionStatus.WAITING && !postponeApi.isPostponed(session.id());
    }

    StartSessionResponse startSession(UUID elderId, UUID sessionId) {
        SessionRow session = requireSession(elderId, sessionId);
        requireNotEnded(session.status());

        int totalQuestions = repo.countQuestions(sessionId);
        int startNo = session.status() == SessionStatus.WAITING ? 1 : resumeQuestionNo(sessionId, totalQuestions);
        QuestionRow startQuestion = repo.findQuestion(sessionId, startNo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        PreparedAudio audio = prepareQuestionAudio(sessionId, startQuestion);
        Instant now = clock.instant();

        boolean started = Boolean.TRUE.equals(transaction.execute(tx -> {
            SessionRow latest = requireSession(elderId, sessionId);
            requireNotEnded(latest.status());
            boolean startedNow = latest.status() == SessionStatus.WAITING && repo.startSessionIfWaiting(sessionId, now);
            saveAudioChange(sessionId, startQuestion, audio);
            return startedNow;
        }));
        if (started) {
            callWatch.watchCall(elderId, sessionId, now);   // 앱이 꺼져 대답이 끊기면 부분 완료로 닫는다 (NFR-06)
        }

        return new StartSessionResponse(totalQuestions, toQuestionPayload(startQuestion, audio));
    }

    /**
     * 진행 중인 세션에서 이어서 물을 질문 번호. 답이 끝난(RETRY가 아닌) 질문은 건너뛰고,
     * 모두 끝났으면 마지막 질문을 돌려준다(다시 보내면 저장된 END가 와서 통화가 끝난다).
     */
    private int resumeQuestionNo(UUID sessionId, int totalQuestions) {
        Map<Integer, AnswerRow> latestAnswers = repo.findLatestAnswers(sessionId);
        for (int no = 1; no <= totalQuestions; no++) {
            AnswerRow latest = latestAnswers.get(no);
            if (latest == null || latest.next() == NextAction.RETRY) {
                return no;
            }
        }
        return totalQuestions;
    }

    @Override
    public Optional<Instant> findLastActivity(UUID sessionId) {
        return repo.findLastActivity(sessionId);
    }

    @Override
    public void closeIdleCall(UUID elderId, UUID sessionId) {
        try {
            endSession(elderId, sessionId, false);
        } catch (ApiException e) {
            if (e.code() != ErrorCode.SESSION_ENDED) {
                throw e;
            }
        }
    }

    SubmitAnswerResponse submitAnswer(UUID elderId, UUID sessionId, int questionNo, int attempt,
                                      byte[] audioBytes, String contentType, boolean noSpeech) {
        SessionRow session = requireSession(elderId, sessionId);
        requireNotEnded(session.status());
        if (session.status() == SessionStatus.WAITING) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "session not started");
        }

        QuestionRow question = repo.findQuestion(sessionId, questionNo)
                .orElseThrow(() -> new ApiException(ErrorCode.VALIDATION_FAILED, "question not found",
                        Map.of("fields", Map.of("questionNo", "invalid"))));
        Optional<QuestionRow> nextQuestion = repo.findQuestion(sessionId, questionNo + 1);

        Optional<AnswerRow> existing = repo.findAnswer(sessionId, questionNo, attempt);
        if (existing.isPresent() && existing.get().next() != null) {
            return responseForSavedAnswer(sessionId, question, nextQuestion, existing.get());
        }

        String recordingKey = audioStorage.saveRecording(elderId, sessionId, questionNo, attempt, audioBytes);

        AnswerAnalysis analysis;
        try {
            // 앱이 말소리를 듣지 못했으면 전사·분류를 부르지 않는다. 빈 녹음에 대답을 지어내는 일을 막는다
            analysis = noSpeech
                    ? new AnswerAnalysis("", AnswerClassification.UNCONFIRMED, false, UnconfirmedReason.UNRECOGNIZED)
                    : answerAnalyzer.analyzeAnswer(question.text(), question.category(), audioBytes, contentType);
        } catch (AiUnavailableException e) {
            if (existing.isEmpty()) {
                repo.insertFailedAnswer(sessionId, questionNo, attempt, recordingKey, clock.instant());
                throw new ApiException(ErrorCode.TRY_AGAIN, "analysis unavailable");
            }
            NextAction next = nextQuestion.isPresent() ? NextAction.QUESTION : NextAction.END;
            repo.upsertAnswer(sessionId, questionNo, attempt, recordingKey, "",
                    AnswerClassification.UNCONFIRMED, UnconfirmedReason.UNRECOGNIZED, false, next, clock.instant());
            if (next == NextAction.QUESTION) {
                return new SubmitAnswerResponse(NextAction.QUESTION, null,
                        loadQuestionPayload(sessionId, nextQuestion.get()));
            }
            return new SubmitAnswerResponse(NextAction.END, null, null);
        }

        String transcript = analysis.transcript() == null ? "" : analysis.transcript();
        UnconfirmedReason unconfirmedReason = analysis.answer() == AnswerClassification.UNCONFIRMED
                ? analysis.unconfirmedReason()
                : null;

        if (analysis.risk()) {
            List<QuestionRow> allQuestions = repo.findQuestions(sessionId);
            Map<Integer, AnswerRow> latestAnswers = new LinkedHashMap<>(repo.findLatestAnswers(sessionId));
            latestAnswers.put(questionNo, new AnswerRow(
                    questionNo, attempt, recordingKey, analysis.answer(), unconfirmedReason, true, NextAction.END));

            SessionStatus finalStatus = latestAnswers.size() < allQuestions.size()
                    ? SessionStatus.PARTIAL
                    : SessionStatus.COMPLETED;
            Judgement judgement = judgeApi.judge(buildJudgeRequest(session, finalStatus, allQuestions, latestAnswers));
            Instant now = clock.instant();

            transaction.executeWithoutResult(tx -> {
                SessionRow latest = requireSession(elderId, sessionId);
                requireNotEnded(latest.status());
                repo.upsertAnswer(sessionId, questionNo, attempt, recordingKey, transcript,
                        analysis.answer(), unconfirmedReason, true, NextAction.END, now);
                repo.finishSession(sessionId, finalStatus, judgement.sessionResult(), now);
                for (Judgement.QuestionJudgement qj : judgement.questions()) {
                    repo.updateQuestionResult(sessionId, qj.no(), qj.result());
                }
            });
            summaryApi.summarize(sessionId);

            NoticePayload notice = riskEndNotice();
            return new SubmitAnswerResponse(NextAction.END, notice, null);
        }

        // 모호한 대답(AMBIGUOUS)은 알아들은 대답이라 다시 묻지 않고 그대로 기록한 뒤 다음으로 넘어간다
        if (analysis.answer() == AnswerClassification.UNCONFIRMED && attempt == 1
                && unconfirmedReason != UnconfirmedReason.AMBIGUOUS) {
            repo.upsertAnswer(sessionId, questionNo, attempt, recordingKey, transcript,
                    AnswerClassification.UNCONFIRMED, unconfirmedReason, false, NextAction.RETRY, clock.instant());
            NoticePayload notice = retryNotice();
            QuestionPayload sameQuestion = loadQuestionPayload(sessionId, question);
            return new SubmitAnswerResponse(NextAction.RETRY, notice, sameQuestion);
        }

        NextAction next = nextQuestion.isPresent() ? NextAction.QUESTION : NextAction.END;
        repo.upsertAnswer(sessionId, questionNo, attempt, recordingKey, transcript,
                analysis.answer(), unconfirmedReason, false, next, clock.instant());
        if (next == NextAction.QUESTION) {
            return new SubmitAnswerResponse(NextAction.QUESTION, null,
                    loadQuestionPayload(sessionId, nextQuestion.get()));
        }
        return new SubmitAnswerResponse(NextAction.END, null, null);
    }

    EndSessionResponse endSession(UUID elderId, UUID sessionId, boolean closedByUser) {
        SessionRow session = requireSession(elderId, sessionId);
        requireNotEnded(session.status());

        List<QuestionRow> allQuestions = repo.findQuestions(sessionId);
        Map<Integer, AnswerRow> latestAnswers = repo.findLatestAnswers(sessionId);
        int answeredCount = latestAnswers.size();
        SessionStatus finalStatus = (closedByUser || answeredCount < allQuestions.size())
                ? SessionStatus.PARTIAL
                : SessionStatus.COMPLETED;

        Judgement judgement = judgeApi.judge(buildJudgeRequest(session, finalStatus, allQuestions, latestAnswers));
        Instant now = clock.instant();

        transaction.executeWithoutResult(tx -> {
            SessionRow latest = requireSession(elderId, sessionId);
            requireNotEnded(latest.status());
            repo.finishSession(sessionId, finalStatus, judgement.sessionResult(), now);
            for (Judgement.QuestionJudgement qj : judgement.questions()) {
                repo.updateQuestionResult(sessionId, qj.no(), qj.result());
            }
        });
        summaryApi.summarize(sessionId);

        return new EndSessionResponse(finalStatus, answeredCount);
    }

    private SubmitAnswerResponse responseForSavedAnswer(UUID sessionId, QuestionRow question,
                                                        Optional<QuestionRow> nextQuestion, AnswerRow saved) {
        return switch (saved.next()) {
            case QUESTION -> new SubmitAnswerResponse(NextAction.QUESTION, null,
                    loadQuestionPayload(sessionId, nextQuestion.orElseThrow()));
            case RETRY -> new SubmitAnswerResponse(NextAction.RETRY,
                    retryNotice(),
                    loadQuestionPayload(sessionId, question));
            case END -> new SubmitAnswerResponse(NextAction.END,
                    Boolean.TRUE.equals(saved.risk()) ? riskEndNotice() : null,
                    null);
        };
    }

    private QuestionPayload loadQuestionPayload(UUID sessionId, QuestionRow question) {
        PreparedAudio audio = prepareQuestionAudio(sessionId, question);
        saveAudioChange(sessionId, question, audio);
        return toQuestionPayload(question, audio);
    }

    /**
     * 저장된 질문 음성이 없으면 다시 합성한다. 합성도 실패하면 503 대신:
     * 기본·지병 질문은 같은 카테고리의 대체 문장과 미리 만든 음성으로 바꾸고, 약 이름이 들어간 질문과 직접 질문은 빈 음성으로 보낸다.
     */
    private PreparedAudio prepareQuestionAudio(UUID sessionId, QuestionRow question) {
        Optional<byte[]> stored = audioStorage.readQuestionAudio(question.audioKey());
        if (stored.isPresent()) {
            return new PreparedAudio(question.text(), stored.get(), null, false);
        }
        try {
            byte[] synthesized = tts.synthesize(question.text(), SPEAKING_RATE);
            String key = audioStorage.saveQuestionAudio(sessionId, question.no(), synthesized);
            return new PreparedAudio(question.text(), synthesized, key, false);
        } catch (AiUnavailableException e) {
            return fallbackAudio(sessionId, question);
        }
    }

    private PreparedAudio fallbackAudio(UUID sessionId, QuestionRow question) {
        Optional<SystemAudio.FallbackQuestion> fallback = question.category() == Category.CUSTOM
                ? Optional.empty()
                : systemAudio.fallbackQuestion(question.category(), question.disease());
        // 복약 질문은 이름 없는 대체 문장과 같을 때만 바꾼다 (약 이름이 들어간 문장은 미리 만들 수 없다)
        boolean replaceable = fallback.isPresent() && fallback.get().audio().length > 0
                && (question.category() != Category.MEDICATION || fallback.get().text().equals(question.text()));
        if (!replaceable) {
            return new PreparedAudio(question.text(), new byte[0], null, false);
        }
        byte[] audio = fallback.get().audio();
        String key = audioStorage.saveQuestionAudio(sessionId, question.no(), audio);
        return new PreparedAudio(fallback.get().text(), audio, key, true);
    }

    private void saveAudioChange(UUID sessionId, QuestionRow question, PreparedAudio audio) {
        if (audio.replacedWithFallback()) {
            repo.replaceQuestionWithFallback(sessionId, question.no(), audio.text(), audio.audioKey());
        } else if (audio.audioKey() != null) {
            repo.updateQuestionAudioKey(sessionId, question.no(), audio.audioKey());
        }
    }

    private NoticePayload retryNotice() {
        return toNoticePayload(SystemAudio.RETRY_NOTICE, systemAudio.retryNotice());
    }

    private NoticePayload riskEndNotice() {
        return toNoticePayload(SystemAudio.RISK_END_NOTICE, systemAudio.riskEndNotice());
    }

    private static NoticePayload toNoticePayload(String text, byte[] audio) {
        return new NoticePayload(text, Base64.getEncoder().encodeToString(audio));
    }

    private static QuestionPayload toQuestionPayload(QuestionRow question, PreparedAudio audio) {
        return new QuestionPayload(question.no(), audio.text(), Base64.getEncoder().encodeToString(audio.bytes()));
    }

    private SessionRow requireSession(UUID elderId, UUID sessionId) {
        return repo.findSessionByIdAndElder(sessionId, elderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void requireNotEnded(SessionStatus status) {
        if (status == SessionStatus.COMPLETED
                || status == SessionStatus.PARTIAL
                || status == SessionStatus.NO_ANSWER) {
            throw new ApiException(ErrorCode.SESSION_ENDED, "session already ended");
        }
    }

    private static JudgeRequest buildJudgeRequest(SessionRow session, SessionStatus finalStatus,
                                                  List<QuestionRow> allQuestions,
                                                  Map<Integer, AnswerRow> latestAnswers) {
        List<JudgeRequest.Question> questions = allQuestions.stream()
                .map(q -> {
                    AnswerRow ans = latestAnswers.get(q.no());
                    return new JudgeRequest.Question(
                            q.no(),
                            q.category(),
                            q.disease(),
                            ans == null ? null : ans.answer(),
                            ans == null ? null : ans.unconfirmedReason(),
                            ans != null && Boolean.TRUE.equals(ans.risk()));
                })
                .toList();
        return new JudgeRequest(session.id(), session.elderId(), session.checkDate(), finalStatus, questions);
    }
}
