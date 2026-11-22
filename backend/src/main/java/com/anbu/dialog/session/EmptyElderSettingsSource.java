package com.anbu.dialog.session;

import com.anbu.question.api.QuestionRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** 임시 구현: 계정 api가 생기기 전까지 빈 설정을 돌려준다(기본 6문항만 나온다). 계정 api 연결 때 지운다. */
@Component
class EmptyElderSettingsSource implements ElderSettingsSource {

    @Override
    public QuestionRequest getElderSettings(UUID elderId) {
        return new QuestionRequest(List.of(), List.of(), List.of());
    }
}
