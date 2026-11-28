package com.anbu.schedule.api;

import java.util.UUID;

/**
 * 나중에 받기 기록 조회 (03 §4.2). 나중에 받기는 세션당 1회라, 음성 대화가 현재 세션의 {@code canPostpone}을 정할 때 부른다.
 */
public interface PostponeApi {

    /** 이 세션에서 이미 나중에 받기를 했는지 */
    boolean isPostponed(UUID sessionId);
}
