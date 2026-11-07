package com.anbu.elder.question;

import com.anbu.common.ApiException;
import com.anbu.elder.Elder;
import com.anbu.elder.ElderAccess;
import com.anbu.elder.question.QuestionDtos.ActiveConfig;
import com.anbu.elder.question.QuestionDtos.ConfigSnapshot;
import com.anbu.elder.question.QuestionDtos.QuestionConfigResponse;
import com.anbu.elder.question.QuestionDtos.Requirement;
import com.anbu.elder.question.QuestionDtos.RequirementType;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 질문 구성 미리보기 · 확정 (연결점 2, v4 5.1 · 부록 E).
 *
 * <p>매 통화 필수 질문 = 기본 6영역 + 등록 질병 수 + 활성 고정 질문 수 (결정 0002).
 * 확정해도 LLM · TTS로 질문지를 미리 만들지 않는다. 실제 문장은 통화 중에 BE-A가 만든다.
 * 중간 MVP의 3~4턴 줄이기는 통화 계획(CallPlanService)에서 하고, 구성은 최종 기준 그대로 둔다.
 */
@Service
public class QuestionConfigService {

    private final QuestionConfigRepository configs;
    private final FixedQuestionRepository fixedQuestions;
    private final ElderAccess access;
    private final JsonMapper json;
    private final Clock clock;

    public QuestionConfigService(QuestionConfigRepository configs, FixedQuestionRepository fixedQuestions,
                                 ElderAccess access, JsonMapper json, Clock clock) {
        this.configs = configs;
        this.fixedQuestions = fixedQuestions;
        this.access = access;
        this.json = json;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public QuestionConfigResponse get(UUID elderId) {
        Elder elder = access.owned(elderId);
        ConfigSnapshot preview = snapshotOf(elder);
        Optional<QuestionConfig> active = configs.findByElderIdAndStatus(elderId, QuestionConfigStatus.ACTIVE);
        return new QuestionConfigResponse(preview, active.map(this::activeView).orElse(null),
                active.map(c -> !read(c).equals(preview)).orElse(true), warnings(preview));
    }

    /** 지금 설정을 검사하고 새 ACTIVE 버전으로 확정한다. 이전 구성은 ARCHIVED. 바뀐 게 없으면 그대로 돌려준다. */
    @Transactional
    public QuestionConfigResponse activate(UUID elderId) {
        Elder elder = access.ownedForUpdate(elderId);
        ConfigSnapshot snapshot = snapshotOf(elder);
        List<String> warnings = warnings(snapshot);
        if (snapshot.checkTimes().isEmpty()) {
            throw ApiException.rule("CONFIG_INVALID", "안부 시간을 먼저 정해 주세요.", Map.of("field", "checkTimes"));
        }

        Optional<QuestionConfig> current = configs.findByElderIdAndStatus(elderId, QuestionConfigStatus.ACTIVE);
        if (current.isPresent() && read(current.get()).equals(snapshot)) {
            return new QuestionConfigResponse(snapshot, activeView(current.get()), false, warnings);
        }
        current.ifPresent(c -> {
            c.archive();
            configs.flush(); // ACTIVE는 어르신당 하나(부분 UNIQUE)라서 먼저 내린다
        });
        Instant now = clock.instant();
        QuestionConfig next = configs.save(QuestionConfig.active(
                elderId, configs.maxVersion(elderId) + 1, json.writeValueAsString(snapshot), now));
        elder.activateConfig(next.getId());
        return new QuestionConfigResponse(snapshot, activeView(next), false, warnings);
    }

    /** 어르신 응답의 configNeedsValidation 칸. 확정한 구성과 지금 설정이 다르면 true. */
    @Transactional(readOnly = true)
    public boolean needsValidation(Elder elder) {
        return configs.findByElderIdAndStatus(elder.getId(), QuestionConfigStatus.ACTIVE)
                .map(c -> !read(c).equals(snapshotOf(elder)))
                .orElse(true);
    }

    /** 통화 계획(CallPlanService)이 가져갈 확정 구성. 아직 확정 전이면 비어 있다. */
    @Transactional(readOnly = true)
    public Optional<ActiveConfig> activeConfig(UUID elderId) {
        return configs.findByElderIdAndStatus(elderId, QuestionConfigStatus.ACTIVE).map(this::activeView);
    }

    ConfigSnapshot snapshotOf(Elder elder) {
        List<Requirement> reqs = new ArrayList<>();
        for (Category c : Category.values()) {
            reqs.add(new Requirement("BASE:" + c, RequirementType.BASE, c, null, null, null, null, null));
        }
        // 질병 질문의 영역 · 답변 틀은 condition-rules.json이 정한다. 여기서는 요구사항 자리만 만든다
        elder.getConditions().forEach(cond -> reqs.add(new Requirement(
                "DISEASE:" + cond.conditionId(), RequirementType.DISEASE, null, cond.conditionId(),
                null, null, null, null)));
        fixedQuestions.findByElderIdAndStatusOrderByCreatedAt(elder.getId(), FixedQuestionStatus.ACTIVE)
                .forEach(q -> reqs.add(new Requirement(
                        "CUSTOM:" + q.getId() + ":" + q.getRevision(), RequirementType.CUSTOM, null, null,
                        q.getId(), q.getRevision(), q.getText(), q.getAnswerFrame())));
        return new ConfigSnapshot(List.copyOf(reqs), elder.getCheckTimes(), reqs.size());
    }

    private static List<String> warnings(ConfigSnapshot s) {
        List<String> w = new ArrayList<>();
        if (s.checkTimes().isEmpty()) {
            w.add("안부 시간이 아직 없습니다.");
        }
        return w;
    }

    private ActiveConfig activeView(QuestionConfig c) {
        return new ActiveConfig(c.getId(), c.getVersion(), c.getStatus(), c.getValidatedAt(), read(c));
    }

    private ConfigSnapshot read(QuestionConfig c) {
        return json.readValue(c.getConfigJson(), ConfigSnapshot.class);
    }
}
