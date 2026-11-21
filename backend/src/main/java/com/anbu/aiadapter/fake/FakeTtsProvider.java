package com.anbu.aiadapter.fake;

import com.anbu.aiadapter.api.TtsProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 외부 API를 부르지 않는 TTS. {@code anbu.ai.provider=fake}(기본값)일 때 쓴다. 빈 바이트 배열을 돌려준다. */
@Component
@ConditionalOnProperty(prefix = "anbu.ai", name = "provider", havingValue = "fake", matchIfMissing = true)
public class FakeTtsProvider implements TtsProvider {

    @Override
    public byte[] synthesize(String text, double speakingRate) {
        return new byte[0];
    }
}
