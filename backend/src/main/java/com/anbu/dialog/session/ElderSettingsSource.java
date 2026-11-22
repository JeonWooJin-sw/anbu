package com.anbu.dialog.session;

import com.anbu.question.api.QuestionRequest;
import java.util.UUID;

/**
 * 세션을 열 때 고령자 설정(지병·복약 이름·직접 질문, 등록 순)을 받는 자리 (I-02).
 * 계정의 {@code getElderSettings(elderId)}(결정 #38)가 생기면 그 호출로 바꾼다.
 */
public interface ElderSettingsSource {

    QuestionRequest getElderSettings(UUID elderId);
}
