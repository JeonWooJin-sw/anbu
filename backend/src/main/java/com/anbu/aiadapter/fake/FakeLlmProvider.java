package com.anbu.aiadapter.fake;

import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 외부 API를 부르지 않는 LLM. {@code anbu.ai.provider=fake}(기본값)일 때 쓴다.
 * 요약 용도는 고정 요약을, 분류 용도는 Fake 전사 그대로 상태 좋음을, 그 밖에는 빈 JSON 객체를 돌려준다.
 */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "fake", matchIfMissing = true)
public class FakeLlmProvider implements LlmProvider {

    static final String SUMMARY = "{\"oneLine\":\"(Fake) 오늘 상태 한 줄\",\"summary\":\"(Fake) 어르신 대답으로 만든 AI 요약\"}";
    static final String CLASSIFY = "{\"transcript\":\"(Fake 전사) 네, 괜찮아요.\",\"answer\":\"POSITIVE\",\"risk\":false}";

    @Override
    public String generateText(LlmPurpose purpose, String prompt) {
        if (purpose == LlmPurpose.SUMMARY) {
            return SUMMARY;
        }
        if (purpose == LlmPurpose.CLASSIFY) {
            return CLASSIFY;
        }
        return "{}";
    }
}
