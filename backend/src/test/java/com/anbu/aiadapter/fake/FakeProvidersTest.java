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
    void 다른_구현을_고르면_Fake는_빠진다() {
        context.withPropertyValues("anbu.ai.provider=google")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(SttProvider.class).doesNotHaveBean(TtsProvider.class)
                        .doesNotHaveBean(LlmProvider.class));
    }
}
