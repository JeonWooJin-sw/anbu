package com.anbu.schedule;

import com.anbu.common.contract.AnswerClassification;
import com.anbu.common.contract.Category;
import com.anbu.common.contract.QuestionResult;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.common.contract.UnconfirmedReason;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * rules.yaml의 질문별 · 세션 판정 부분 (packages/catalog/rules.yaml).
 * 읽을 때 값이 공용 상수에 없거나 빠진 항목이 있으면 기동을 멈춘다 (잘못된 규칙으로 판정하지 않게).
 */
record JudgeRules(
        QuestionResult riskResult,
        Map<AnswerClassification, QuestionResult> answerResult,
        Map<Category, Map<AnswerClassification, QuestionResult>> overrides,
        Set<SessionStatus> judgedStatus,
        List<SessionResult> severity,
        double unconfirmedCautionRatio,
        Set<UnconfirmedReason> unconfirmedCautionReasons) {

    static final String RESOURCE = "/catalog/rules.yaml";

    static JudgeRules load() {
        try (InputStream in = JudgeRules.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException(RESOURCE + " not found. Run ./gradlew syncCatalog");
            Map<String, Object> root = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            return parse(root);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + RESOURCE, e);
        }
    }

    @SuppressWarnings("unchecked")
    static JudgeRules parse(Map<String, Object> root) {
        Map<String, Object> q = (Map<String, Object>) require(root, "question");
        Map<String, Object> s = (Map<String, Object>) require(root, "session");

        Map<AnswerClassification, QuestionResult> answer = new EnumMap<>(AnswerClassification.class);
        ((Map<String, String>) require(q, "answer")).forEach((k, v) ->
                answer.put(AnswerClassification.valueOf(k), QuestionResult.valueOf(v)));
        if (answer.size() != AnswerClassification.values().length) {
            throw new IllegalStateException("rules.yaml question.answer must map every AnswerClassification");
        }

        Map<Category, Map<AnswerClassification, QuestionResult>> overrides = new EnumMap<>(Category.class);
        for (Map<String, String> o : (List<Map<String, String>>) q.getOrDefault("overrides", List.of())) {
            overrides.computeIfAbsent(Category.valueOf(o.get("category")), c -> new EnumMap<>(AnswerClassification.class))
                    .put(AnswerClassification.valueOf(o.get("answer")), QuestionResult.valueOf(o.get("result")));
        }

        Set<SessionStatus> judged = EnumSet.noneOf(SessionStatus.class);
        ((List<String>) require(s, "judged_status")).forEach(v -> judged.add(SessionStatus.valueOf(v)));

        List<SessionResult> severity = new ArrayList<>();
        ((List<String>) require(s, "severity")).forEach(v -> severity.add(SessionResult.valueOf(v)));
        if (severity.size() != SessionResult.values().length) {
            throw new IllegalStateException("rules.yaml session.severity must list every SessionResult");
        }

        double ratio = ((Number) require(s, "unconfirmed_caution_ratio")).doubleValue();
        if (ratio < 0 || ratio > 1) throw new IllegalStateException("unconfirmed_caution_ratio must be 0..1");

        Set<UnconfirmedReason> cautionReasons = EnumSet.noneOf(UnconfirmedReason.class);
        ((List<String>) require(s, "unconfirmed_caution_reasons"))
                .forEach(v -> cautionReasons.add(UnconfirmedReason.valueOf(v)));

        return new JudgeRules(QuestionResult.valueOf((String) require(q, "risk")), answer, overrides,
                judged, List.copyOf(severity), ratio, Set.copyOf(cautionReasons));
    }

    private static Object require(Map<String, Object> map, String key) {
        Object v = map.get(key);
        if (v == null) throw new IllegalStateException("rules.yaml missing: " + key);
        return v;
    }
}
