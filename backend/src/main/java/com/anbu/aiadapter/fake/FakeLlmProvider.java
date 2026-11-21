package com.anbu.aiadapter.fake;

import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 외부 API를 부르지 않는 LLM. {@code anbu.ai.provider=fake}(기본값)일 때 쓴다. 빈 JSON 객체를 돌려준다. */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "fake", matchIfMissing = true)
public class FakeLlmProvider implements LlmProvider {

    @Override
    public String generateText(LlmPurpose purpose, String prompt) {
        return "{}";
    }
}
