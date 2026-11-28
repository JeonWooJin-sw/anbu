package com.anbu.question;

import static com.anbu.common.contract.Category.MEAL;
import static com.anbu.common.contract.Category.MEDICATION;
import static com.anbu.common.contract.Category.MEMORY;
import static com.anbu.common.contract.Category.MOOD;
import static com.anbu.common.contract.Category.PAIN;
import static com.anbu.common.contract.Category.SLEEP;

import com.anbu.aiadapter.api.AiUnavailableException;
import com.anbu.aiadapter.api.LlmProvider;
import com.anbu.aiadapter.api.LlmPurpose;
import com.anbu.aiadapter.api.TtsProvider;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.Disease;
import com.anbu.question.api.GeneratedQuestion;
import com.anbu.question.api.QuestionGenerator;
import com.anbu.question.api.QuestionRequest;
import com.anbu.question.api.QuestionSource;
import com.anbu.question.api.SystemAudio;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 질문 목록을 03-spec §2 순서로 구성하고, 직접 질문 밖의 문장을 LLM 1회 호출로 만든 뒤 질문마다 음성을 만든다.
 * LLM이 실패하거나(어댑터 시간 제한 4초 + 재시도 1회 ≈ 8초) 문장이 규칙에 맞지 않으면 그 질문은 대체 문장을 쓴다.
 * 프롬프트·대체 문장·문장 규칙 단어는 packages/catalog의 복사본을 읽는다.
 */
@Service
public class QuestionGenerationService implements QuestionGenerator {

    static final String PROMPT = "catalog/prompts/question-generate.v1.txt";
    static final String FALLBACKS = "catalog/fallback-questions.json";
    static final String RULES = "catalog/question-rules.json";
    static final double SPEAKING_RATE = 0.85;

    private static final List<Category> BASIC_CATEGORIES = List.of(SLEEP, MEAL, PAIN, MEDICATION, MOOD, MEMORY);
    private static final String SENTENCE_ENDS = ".?!\n\r";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    /** LLM이 문장을 만들 질문 하나. */
    private record Slot(int no, Category category, Disease disease) {
    }

    record Fallbacks(Map<Category, String> categories, String medicationWithName, Map<Disease, String> diseases) {
    }

    record Rules(List<String> politeEndings, List<String> forbiddenExpressions, List<String> negativeExpressions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LlmQuestions(List<LlmQuestion> questions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LlmQuestion(Integer no, String text) {
    }

    private final LlmProvider llm;
    private final TtsProvider tts;
    private final String prompt;
    private final Fallbacks fallbacks;
    private final Rules rules;
    private final SystemAudio systemAudio;

    public QuestionGenerationService(LlmProvider llm, TtsProvider tts, SystemAudio systemAudio) {
        this.llm = llm;
        this.tts = tts;
        this.systemAudio = systemAudio;
        this.prompt = readResource(PROMPT);
        this.fallbacks = JSON.readValue(readResource(FALLBACKS), Fallbacks.class);
        this.rules = JSON.readValue(readResource(RULES), Rules.class);
    }

    @Override
    public List<GeneratedQuestion> generateQuestions(QuestionRequest request) {
        List<Slot> slots = new ArrayList<>();
        for (Category category : BASIC_CATEGORIES) {
            slots.add(new Slot(slots.size() + 1, category, null));
        }
        for (Disease disease : request.diseases()) {
            slots.add(new Slot(slots.size() + 1, Category.DISEASE, disease));
        }

        Map<Integer, String> generated = generate(slots, request.medicationNames());

        List<GeneratedQuestion> questions = new ArrayList<>();
        for (Slot slot : slots) {
            String text = generated.get(slot.no());
            if (followsRules(text)) {
                questions.add(question(slot.no(), slot.category(), slot.disease(), QuestionSource.LLM, text));
            } else {
                questions.add(fallbackQuestion(slot, request.medicationNames()));
            }
        }
        for (String custom : request.customQuestions()) {
            questions.add(question(questions.size() + 1, Category.CUSTOM, null, QuestionSource.CUSTOM, custom));
        }
        return questions;
    }

    /** LLM 1회 호출로 번호별 문장을 받는다. 실패하거나 형식이 맞지 않으면 빈 맵. */
    private Map<Integer, String> generate(List<Slot> slots, List<String> medicationNames) {
        StringBuilder items = new StringBuilder();
        for (Slot slot : slots) {
            items.append(slot.no()).append(". ").append(slot.category());
            if (slot.category() == MEDICATION && !medicationNames.isEmpty()) {
                items.append(": ").append(String.join(", ", medicationNames));
            }
            if (slot.disease() != null) {
                items.append(": ").append(slot.disease());
            }
            items.append('\n');
        }
        try {
            String response = llm.generateText(LlmPurpose.QUESTION, prompt.replace("{items}", items.toString().strip()));
            LlmQuestions parsed = JSON.readValue(response, LlmQuestions.class);
            Map<Integer, String> texts = new HashMap<>();
            if (parsed.questions() != null) {
                for (LlmQuestion q : parsed.questions()) {
                    if (q != null && q.no() != null && q.text() != null) {
                        texts.putIfAbsent(q.no(), q.text().strip());
                    }
                }
            }
            return texts;
        } catch (AiUnavailableException | JacksonException e) {
            return Map.of();
        }
    }

    /** 한 문장 · 존댓말 의문형 끝맺음 · 진단·처방·복용 지시 표현 없음 · 부정의문 표현 없음. 단어는 question-rules.json. */
    private boolean followsRules(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length() - 1; i++) {
            if (SENTENCE_ENDS.indexOf(text.charAt(i)) >= 0) {
                return false;
            }
        }
        return rules.politeEndings().stream().anyMatch(text::endsWith)
                && rules.forbiddenExpressions().stream().noneMatch(text::contains)
                && rules.negativeExpressions().stream().noneMatch(text::contains);
    }

    /** 대체 문장 질문. 약 이름이 들어간 문장만 음성을 합성하고, 나머지는 미리 만든 음성을 쓴다. */
    private GeneratedQuestion fallbackQuestion(Slot slot, List<String> medicationNames) {
        if (slot.disease() == null && slot.category() == MEDICATION && !medicationNames.isEmpty()) {
            return question(slot.no(), slot.category(), null, QuestionSource.FALLBACK,
                    fallbacks.medicationWithName().replace("{name}", String.join(", ", medicationNames)));
        }
        SystemAudio.FallbackQuestion fallback = systemAudio.fallbackQuestion(slot.category(), slot.disease())
                .orElseThrow();
        byte[] audio = fallback.audio().length == 0 ? null : fallback.audio();
        return new GeneratedQuestion(slot.no(), slot.category(), slot.disease(), QuestionSource.FALLBACK,
                fallback.text(), audio);
    }

    /** 음성을 만들지 못하면 audio를 null로 둔다 (음성 대화가 통화 시작 때 다시 만든다, 03-spec §5.1). */
    private GeneratedQuestion question(int no, Category category, Disease disease, QuestionSource source, String text) {
        byte[] audio;
        try {
            audio = tts.synthesize(text, SPEAKING_RATE);
        } catch (AiUnavailableException e) {
            audio = null;
        }
        return new GeneratedQuestion(no, category, disease, source, text, audio);
    }

    static String readResource(String path) {
        try (InputStream in = QuestionGenerationService.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("catalog file not found: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("catalog file not readable: " + path, e);
        }
    }
}
