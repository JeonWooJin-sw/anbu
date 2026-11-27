package com.anbu.question;

import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.question.api.SystemAudio;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * 클래스패스 {@code system-audio/}의 mp3를 읽어 돌려준다. 대체 문장은 catalog/fallback-questions.json을 따른다.
 * 파일 이름: {@code fallback-{카테고리 또는 지병}.mp3}, {@code notice-retry.mp3}, {@code notice-risk-end.mp3}.
 */
@Service
class SystemAudioService implements SystemAudio {

    private static final String DIR = "system-audio/";

    private final QuestionGenerationService.Fallbacks fallbacks = JsonMapper.builder().build().readValue(
            QuestionGenerationService.readResource(QuestionGenerationService.FALLBACKS),
            QuestionGenerationService.Fallbacks.class);

    @Override
    public byte[] retryNotice() {
        return read("notice-retry");
    }

    @Override
    public byte[] riskEndNotice() {
        return read("notice-risk-end");
    }

    @Override
    public Optional<FallbackQuestion> fallbackQuestion(Category category, Disease disease) {
        String text = disease != null ? fallbacks.diseases().get(disease) : fallbacks.categories().get(category);
        if (text == null) {
            return Optional.empty();
        }
        return Optional.of(new FallbackQuestion(text, read("fallback-" + (disease != null ? disease : category))));
    }

    private static byte[] read(String name) {
        try (InputStream in = SystemAudioService.class.getClassLoader().getResourceAsStream(DIR + name + ".mp3")) {
            return in == null ? new byte[0] : in.readAllBytes();
        } catch (IOException e) {
            return new byte[0];
        }
    }
}
