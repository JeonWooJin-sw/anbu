package com.anbu.aiadapter.fake;

import com.anbu.aiadapter.api.SttProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 외부 API를 부르지 않는 STT. {@code anbu.ai.provider=fake}(기본값)일 때 쓴다. 항상 같은 전사를 돌려준다. */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "fake", matchIfMissing = true)
public class FakeSttProvider implements SttProvider {

    static final String TRANSCRIPT = "(Fake 전사) 네, 괜찮아요.";

    @Override
    public String transcribe(byte[] audio, String mimeType) {
        return TRANSCRIPT;
    }
}
