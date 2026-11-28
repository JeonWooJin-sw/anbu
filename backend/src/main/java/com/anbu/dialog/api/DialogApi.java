package com.anbu.dialog.api;

import com.anbu.common.contract.SessionStatus;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 음성 대화가 다른 모듈에 내주는 기능 (03 §5.1, 02 §5.1 I-01, 결정 #38).
 * 대화 테이블(`sessions` · `session_questions` · `answers`)은 음성 대화만 쓰고, 다른 모듈은 이 인터페이스로만 읽고 쓴다.
 */
public interface DialogApi {

    /**
     * 세션을 열고 그날 질문 문장 · 음성을 준비한 뒤 세션 ID를 돌려준다. 새 세션은 `WAITING`.
     * 같은 고령자 · 같은 {@code scheduledAt}의 세션이 이미 있으면 새로 만들지 않고 그 ID를 돌려준다.
     * 일정·알림의 정시 안부(`SCHEDULED`)와 ring-now(`RING_NOW`)가 부른다.
     *
     * @param scheduledAt 안부 시각 (UTC). `check_date`는 이 시각의 Asia/Seoul 날짜
     */
    UUID openSession(UUID elderId, Instant scheduledAt, SessionTrigger trigger);

    /**
     * 세션 상태. 일정·알림이 응답 확인(통화 시작 여부)에 쓴다.
     *
     * @throws java.util.NoSuchElementException 없는 세션
     */
    SessionStatus getSessionStatus(UUID sessionId);

    /** 이 세션이 이 고령자의 것인지. 없는 세션이면 false. 일정·알림이 나중에 받기 요청을 확인할 때 쓴다. */
    boolean isSessionOf(UUID sessionId, UUID elderId);

    /**
     * 미응답(`NO_ANSWER`)으로 기록한다 (R-10 확정 때).
     * 통화가 이미 시작됐거나 끝난 세션이면 바꾸지 않는다 (03 §4.1 "이미 통화가 시작됐거나 끝난 세션이면 아무것도 하지 않는다").
     */
    void markNoAnswer(UUID sessionId);

    /**
     * 기간(Asia/Seoul, 양 끝 포함) 안의 날짜별 대답 분류. `judge`의 연속 조건(R-20~22)에 쓴다.
     * 하루에 세션이 여럿이면 그날 마지막 세션만. 세션이 없는 날은 목록에 없다.
     */
    List<DayAnswers> getRecentAnswers(UUID elderId, LocalDate from, LocalDate to);

    /**
     * 그날(Asia/Seoul) 마지막 세션의 기록. 안부 결과 조회(요약 조회)에 쓴다. 세션이 없으면 비어 있다.
     * 하루에 세션이 여럿이면(즉시 안부 시작) 그날 마지막 세션이 그날 결과다 (02 §5.3).
     */
    Optional<SessionRecord> getLastSessionOn(UUID elderId, LocalDate date);

    /**
     * 기간(Asia/Seoul, 양 끝 포함) 안의 날짜별 마지막 세션의 상태와 판정. 기간별 이력 조회에 쓴다.
     * 날짜 오름차순이고, 세션이 없는 날은 목록에 없다. 대답은 담지 않는다.
     */
    List<DayStatus> getDayStatuses(UUID elderId, LocalDate from, LocalDate to);

    /** 세션 하나의 기록. 대화 요약 생성에 쓴다. 없으면 비어 있다. */
    Optional<SessionRecord> getSession(UUID sessionId);

    /**
     * 저장된 음성(질문 음성 · 대답 녹음)의 임시 다운로드 주소. {@link SessionRecord.Answer}의 키로 만든다.
     * 키가 비었거나 녹음 버킷이 정해져 있지 않으면(로컬 폴더 저장) 비어 있다.
     *
     * @param validFor 주소가 유효한 시간
     */
    Optional<String> getTemporaryAudioUrl(String audioKey, Duration validFor);
}
