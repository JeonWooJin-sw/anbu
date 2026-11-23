package com.anbu.aiadapter.fake;

import static org.assertj.core.api.Assertions.assertThat;

import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.SttProvider;
import com.anbu.aiadapter.api.TtsProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class FakeProvidersTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(FakeSttProvider.class, FakeTtsProvider.class, FakeLlmProvider.class);

    @Test
    void 설정이_없으면_Fake를_쓴다() {
        context.run(ctx -> assertThat(ctx).hasSingleBean(SttProvider.class).hasSingleBean(TtsProvider.class)
                .hasSingleBean(LlmProvider.class));
    }

    @Test
    void Fake_TTS는_약_1초_무음_mp3를_돌려준다() {
        byte[] mp3 = new FakeTtsProvider().synthesize("어젯밤에는 몇 시간 정도 주무셨나요?", 0.85);

        assertThat(mp3).hasSize(FakeTtsProvider.FRAME_BYTES * FakeTtsProvider.FRAME_COUNT);
        // 모든 프레임이 MPEG 동기 신호(11비트 1)로 시작한다
        for (int i = 0; i < FakeTtsProvider.FRAME_COUNT; i++) {
            int at = i * FakeTtsProvider.FRAME_BYTES;
            assertThat(mp3[at] & 0xFF).isEqualTo(0xFF);
            assertThat(mp3[at + 1] & 0xE0).isEqualTo(0xE0);
        }
    }

    @Test
    void 다른_구현을_고르면_Fake는_빠진다() {
        context.withPropertyValues("anbu.ai.provider=google")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(SttProvider.class).doesNotHaveBean(TtsProvider.class)
                        .doesNotHaveBean(LlmProvider.class));
    }
}
