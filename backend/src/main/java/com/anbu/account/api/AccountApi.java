package com.anbu.account.api;

import java.util.List;
import java.util.UUID;

/**
 * 계정 관리가 다른 모듈에 내주는 조회 (02 §5.1 I-02, 결정 #38).
 */
public interface AccountApi {

    /**
     * 고령자 앱 API 인증. `Authorization: Bearer {deviceToken}`의 토큰 부분을 넘긴다.
     *
     * @throws com.anbu.common.ApiException `UNAUTHORIZED` — 토큰이 비었거나, 연결이 없거나 끊긴 기기
     */
    UUID resolveElder(String deviceToken);

    /**
     * 세션을 열 때 질문 구성에 쓰는 설정. 목록은 모두 등록 순.
     *
     * @throws java.util.NoSuchElementException 없는 고령자
     */
    ElderSettings getElderSettings(UUID elderId);

    /**
     * 지금 요청한 보호자 (`Authorization: Bearer {accessToken}`). 보호자 API 컨트롤러에서 부른다.
     *
     * @throws com.anbu.common.ApiException `UNAUTHORIZED` — 토큰이 없거나 틀리거나 만료됨
     */
    UUID currentGuardianId();

    /** 이 보호자가 이 고령자의 담당인지 (I-06 `checkLink`). 아니면 부른 쪽에서 404로 응답한다 (NFR-10). */
    boolean isGuardianOf(UUID guardianId, UUID elderId);

    /**
     * 고령자의 담당 보호자. 일정·알림이 보호자 알림을 보낼 때 쓴다.
     *
     * @throws java.util.NoSuchElementException 없는 고령자
     */
    UUID getGuardianId(UUID elderId);

    /** 고령자 기기를 연결했는지. 없는 고령자면 false. 일정·알림이 정시 안부를 열지 정할 때 쓴다. */
    boolean isDeviceLinked(UUID elderId);

    /** 안부 시각을 정한 고령자 전체. 일정·알림이 서버를 띄울 때 매일 스케줄을 다시 맞추는 데 쓴다. */
    List<ElderCallTime> getCallTimes();
}
