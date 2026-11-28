package com.anbu.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.aiadapter.api.TtsProvider;
import com.anbu.aiadapter.fake.FakeLlmProvider;
import com.anbu.aiadapter.fake.FakeTtsProvider;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.question.api.GeneratedQuestion;
import com.anbu.question.api.QuestionRequest;
import com.anbu.question.api.QuestionSource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class QuestionGenerationServiceTest {

    private static final TtsProvider TTS = (text, rate) -> text.getBytes(StandardCharsets.UTF_8);

    private static final List<String> BASIC_FALLBACKS = List.of(
            "어젯밤에는 잠을 잘 주무셨나요?",
            "오늘 식사는 어떻게 하셨어요?",
            "오늘 몸에 아프거나 불편한 곳이 있으세요?",
            "오늘 챙겨 드실 약은 드셨나요?",
            "오늘 기분은 좀 어떠세요?",
            "오늘이 무슨 요일인지 기억나세요?");

    @Test
    void 정해진_순서로_구성하고_직접_질문은_문장_그대로_쓴다() {
        List<String> prompts = new ArrayList<>();
        LlmProvider llm = (purpose, prompt) -> {
            assertThat(purpose).isEqualTo(LlmPurpose.QUESTION);
            prompts.add(prompt);
            return llmJson("1", "2", "3", "4", "5", "6", "7", "8");
        };
        QuestionGenerationService service = new QuestionGenerationService(llm, TTS, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(new QuestionRequest(
                List.of(Disease.ARTHRITIS, Disease.HYPERTENSION), List.of(),
                List.of("손주 전화는 받으셨어요", "산책은 다녀오셨어요?")));

        assertThat(questions).extracting(GeneratedQuestion::no, GeneratedQuestion::category,
                GeneratedQuestion::disease, GeneratedQuestion::source, GeneratedQuestion::text)
                .containsExactly(
                        tuple(1, Category.SLEEP, null, QuestionSource.LLM, "문장 1이세요?"),
                        tuple(2, Category.MEAL, null, QuestionSource.LLM, "문장 2이세요?"),
                        tuple(3, Category.PAIN, null, QuestionSource.LLM, "문장 3이세요?"),
                        tuple(4, Category.MEDICATION, null, QuestionSource.LLM, "문장 4이세요?"),
                        tuple(5, Category.MOOD, null, QuestionSource.LLM, "문장 5이세요?"),
                        tuple(6, Category.MEMORY, null, QuestionSource.LLM, "문장 6이세요?"),
                        tuple(7, Category.DISEASE, Disease.ARTHRITIS, QuestionSource.LLM, "문장 7이세요?"),
                        tuple(8, Category.DISEASE, Disease.HYPERTENSION, QuestionSource.LLM, "문장 8이세요?"),
                        tuple(9, Category.CUSTOM, null, QuestionSource.CUSTOM, "손주 전화는 받으셨어요"),
                        tuple(10, Category.CUSTOM, null, QuestionSource.CUSTOM, "산책은 다녀오셨어요?"));
        assertThat(prompts).hasSize(1);
        assertThat(prompts.get(0))
                .contains("1. SLEEP\n2. MEAL\n3. PAIN\n4. MEDICATION\n5. MOOD\n6. MEMORY\n"
                        + "7. DISEASE: ARTHRITIS\n8. DISEASE: HYPERTENSION")
                .doesNotContain("손주", "산책");
    }

    @Test
    void LLM이_실패하면_모든_질문이_대체_문장이다() {
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> {
            throw new AiUnavailableException("test", null);
        }, TTS, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(new QuestionRequest(
                List.of(Disease.DIABETES), List.of("혈압약", "당뇨약"), List.of()));

        assertThat(questions).extracting(GeneratedQuestion::source).containsOnly(QuestionSource.FALLBACK);
        assertThat(questions).extracting(GeneratedQuestion::text).containsExactly(
                "어젯밤에는 잠을 잘 주무셨나요?",
                "오늘 식사는 어떻게 하셨어요?",
                "오늘 몸에 아프거나 불편한 곳이 있으세요?",
                "오늘 혈압약, 당뇨약은 챙겨 드셨나요?",
                "오늘 기분은 좀 어떠세요?",
                "오늘이 무슨 요일인지 기억나세요?",
                "오늘 혈당은 재 보셨어요?");
    }

    @Test
    void 복약_이름이_있으면_LLM_목록에_넣는다() {
        List<String> prompts = new ArrayList<>();
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> {
            prompts.add(prompt);
            return "{}";
        }, TTS, new SystemAudioService());

        service.generateQuestions(new QuestionRequest(List.of(Disease.DIABETES), List.of("혈압약", "당뇨약"), List.of()));

        assertThat(prompts.get(0)).contains("4. MEDICATION: 혈압약, 당뇨약\n");
    }

    @Test
    void 규칙에_맞지_않거나_빠진_문장만_대체_문장으로_바꾼다() {
        String response = """
                {"questions":[
                  {"no":1,"text":"잘 주무셨어요. 꿈은 꾸셨나요?"},
                  {"no":2,"text":"밥 먹었어?"},
                  {"no":3,"text":"처방받은 곳이 아프세요?"},
                  {"no":4,"text":"약을 안 드셨나요?"},
                  {"no":6,"text":"  어제 무엇을 하셨는지 기억나세요?  "}
                ]}""";
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> response, TTS, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(
                new QuestionRequest(List.of(Disease.HYPERTENSION), List.of(), List.of()));

        assertThat(questions).extracting(GeneratedQuestion::source, GeneratedQuestion::text).containsExactly(
                tuple(QuestionSource.FALLBACK, BASIC_FALLBACKS.get(0)),
                tuple(QuestionSource.FALLBACK, BASIC_FALLBACKS.get(1)),
                tuple(QuestionSource.FALLBACK, BASIC_FALLBACKS.get(2)),
                tuple(QuestionSource.FALLBACK, BASIC_FALLBACKS.get(3)),
                tuple(QuestionSource.FALLBACK, BASIC_FALLBACKS.get(4)),
                tuple(QuestionSource.LLM, "어제 무엇을 하셨는지 기억나세요?"),
                tuple(QuestionSource.FALLBACK, "오늘 혈압은 재 보셨어요?"));
    }

    @Test
    void LLM_응답이_JSON이_아니면_모든_질문이_대체_문장이다() {
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> "질문입니다", TTS, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(
                new QuestionRequest(List.of(Disease.HYPERTENSION), List.of(), List.of()));

        assertThat(questions).extracting(GeneratedQuestion::source).containsOnly(QuestionSource.FALLBACK);
    }

    @Test
    void 질문마다_느린_음성을_만들고_실패한_질문만_음성이_없다() {
        List<Double> rates = new ArrayList<>();
        TtsProvider tts = (text, rate) -> {
            rates.add(rate);
            if (text.equals("산책은 다녀오셨어요?")) {
                throw new AiUnavailableException("test", null);
            }
            return text.getBytes(StandardCharsets.UTF_8);
        };
        QuestionGenerationService service = new QuestionGenerationService(
                (purpose, prompt) -> llmJson("1", "2", "3", "4", "5", "6", "7"), tts, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(new QuestionRequest(
                List.of(Disease.HYPERTENSION), List.of(), List.of("산책은 다녀오셨어요?")));

        assertThat(rates).hasSize(8).containsOnly(0.85);
        assertThat(questions.get(0).audio()).isEqualTo("문장 1이세요?".getBytes(StandardCharsets.UTF_8));
        assertThat(questions.get(7).audio()).isNull();
    }

    @Test
    void 대체_문장은_음성을_합성하지_않고_미리_만든_음성을_쓴다() throws Exception {
        List<String> synthesized = new ArrayList<>();
        TtsProvider tts = (text, rate) -> {
            synthesized.add(text);
            return text.getBytes(StandardCharsets.UTF_8);
        };
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> "{}", tts, new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(new QuestionRequest(
                List.of(Disease.ARTHRITIS), List.of(), List.of()));

        assertThat(synthesized).isEmpty();
        assertThat(questions.get(0).audio()).isEqualTo(stored("fallback-SLEEP"));
        assertThat(questions.get(6).audio()).isEqualTo(stored("fallback-ARTHRITIS"));
        assertThat(questions).allSatisfy(q -> assertThat(q.audio()).isNotEmpty());
    }

    @Test
    void 약_이름이_들어간_대체_문장과_직접_질문만_음성을_합성한다() {
        List<String> synthesized = new ArrayList<>();
        TtsProvider tts = (text, rate) -> {
            synthesized.add(text);
            return text.getBytes(StandardCharsets.UTF_8);
        };
        QuestionGenerationService service = new QuestionGenerationService((purpose, prompt) -> "{}", tts, new SystemAudioService());

        service.generateQuestions(new QuestionRequest(List.of(), List.of("혈압약"), List.of("산책은 다녀오셨어요?")));

        assertThat(synthesized).containsExactly("오늘 혈압약은 챙겨 드셨나요?", "산책은 다녀오셨어요?");
    }

    @Test
    void Fake_LLM과_TTS로도_대체_문장으로_전체_질문과_음성이_나온다() {
        QuestionGenerationService service = new QuestionGenerationService(new FakeLlmProvider(), new FakeTtsProvider(), new SystemAudioService());

        List<GeneratedQuestion> questions = service.generateQuestions(new QuestionRequest(
                List.of(Disease.HYPERTENSION, Disease.DIABETES, Disease.ARTHRITIS), List.of(), List.of()));

        assertThat(questions).hasSize(9);
        assertThat(questions).extracting(GeneratedQuestion::source).containsOnly(QuestionSource.FALLBACK);
        assertThat(questions).allSatisfy(q -> assertThat(q.audio()).isNotNull());
    }

    private static byte[] stored(String name) throws Exception {
        return new ClassPathResource("system-audio/" + name + ".mp3").getContentAsByteArray();
    }

    /** 번호 1부터 "문장 {n}이세요?"를 넣은 LLM 응답. */
    private static String llmJson(String... numbers) {
        List<String> items = new ArrayList<>();
        for (String n : numbers) {
            items.add("{\"no\":" + n + ",\"text\":\"문장 " + n + "이세요?\"}");
        }
        return "{\"questions\":[" + String.join(",", items) + "]}";
    }
}
