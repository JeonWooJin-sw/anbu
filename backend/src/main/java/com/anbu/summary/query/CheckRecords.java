package com.anbu.summary.query;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 결과 조회에 필요한 그날 대화 기록. 대화 기록은 음성 대화(BE-A)만 쓰므로 `dialog.api`로 읽는다 (#38).
 * `dialog.api`가 생기면 그걸 감싸는 구현으로 바꾼다.
 */
interface CheckRecords {

    /** 그날(Asia/Seoul) 마지막 세션. 즉시 안부 시작으로 여러 개면 마지막 것이 그날 결과다 (02 §5.3). 없으면 비어 있음. */
    Optional<Session> lastSessionOn(UUID elderId, LocalDate date);

    record Session(UUID sessionId, SessionStatus status, SessionResult result, Instant startedAt, Instant endedAt,
                   String oneLine, String summary, List<Answer> answers) {}

    /** 저장된 음성의 임시 다운로드 주소. 키가 비었거나 녹음 버킷이 없으면(로컬 폴더 저장) 비어 있음. */
    Optional<String> temporaryAudioUrl(String audioKey, Duration validFor);

    /**
     * 질문 순서대로. {@code transcript}는 대답 원문(전사).
     * {@code unconfirmedReason}은 {@code result}가 {@code UNCONFIRMED}일 때의 사유(모호함 vs 인식 실패).
     * {@code recordingKey}는 대답 녹음(마지막 시도), {@code audioKey}는 질문 음성의 S3 키. 없으면 null.
     */
    record Answer(int no, Category category, String question, String transcript, QuestionResult result,
                  UnconfirmedReason unconfirmedReason, String recordingKey, String audioKey) {}
}
