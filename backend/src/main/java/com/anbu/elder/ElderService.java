package com.anbu.elder;

import com.anbu.common.ApiException;
import com.anbu.elder.ElderDtos.Basic;
import com.anbu.elder.ElderDtos.ConditionInput;
import com.anbu.elder.ElderDtos.CreateElderRequest;
import com.anbu.elder.ElderDtos.ElderResponse;
import com.anbu.elder.ElderDtos.ElderSummary;
import com.anbu.elder.ElderDtos.MedicationInput;
import com.anbu.elder.ElderDtos.MedicationView;
import com.anbu.elder.ElderDtos.UpdateElderRequest;
import com.anbu.elder.consent.ConsentService;
import com.anbu.elder.question.QuestionConfigService;
import com.anbu.guardian.CurrentGuardian;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 어르신 등록 · 기본 정보 · 질병 · 복약 · 안부 시간 저장 (G05, G06의 시간 부분). */
@Service
public class ElderService {

    static final String DEFAULT_TIMEZONE = "Asia/Seoul";
    static final String OTHER_CONDITION = "OTHER";
    static final int MAX_MEDICATIONS = 10;

    private final ElderRepository elders;
    private final ElderMemberRepository members;
    private final ElderAccess access;
    private final CurrentGuardian currentGuardian;
    private final ConsentService consents;
    private final QuestionConfigService questionConfigs;
    private final Clock clock;
    private final int maxCheckTimes;
    private final int minCheckIntervalMinutes;

    public ElderService(ElderRepository elders, ElderMemberRepository members, ElderAccess access,
                        CurrentGuardian currentGuardian, ConsentService consents,
                        QuestionConfigService questionConfigs, Clock clock,
                        @Value("${anbu.elder.max-check-times}") int maxCheckTimes,
                        @Value("${anbu.elder.min-check-interval-minutes}") int minCheckIntervalMinutes) {
        this.elders = elders;
        this.members = members;
        this.access = access;
        this.currentGuardian = currentGuardian;
        this.consents = consents;
        this.questionConfigs = questionConfigs;
        this.clock = clock;
        this.maxCheckTimes = maxCheckTimes;
        this.minCheckIntervalMinutes = minCheckIntervalMinutes;
    }

    @Transactional
    public ElderResponse create(CreateElderRequest req) {
        UUID guardianId = currentGuardian.id();
        Instant now = clock.instant();
        Elder elder = Elder.create(UUID.randomUUID(), req.basic().displayName(), DEFAULT_TIMEZONE, now);
        apply(elder, req.basic(), req.conditions(), req.medications(), req.checkTimes());
        elders.save(elder);
        members.save(ElderMember.owner(elder.getId(), guardianId, now));
        return view(elder);
    }

    @Transactional(readOnly = true)
    public ElderResponse get(UUID elderId) {
        return view(access.owned(elderId));
    }

    @Transactional(readOnly = true)
    public List<ElderSummary> list() {
        return elders.findAllOwned(currentGuardian.id()).stream()
                .map(e -> new ElderSummary(e.getId(), e.getDisplayName(), e.getRelationship(), e.getStatus()))
                .toList();
    }

    @Transactional
    public ElderResponse update(UUID elderId, UpdateElderRequest req) {
        Elder elder = access.owned(elderId);
        if (elder.getVersion() != req.version()) {
            throw ApiException.versionConflict();
        }
        apply(elder, req.basic(), req.conditions(), req.medications(), req.checkTimes());
        elder.touch(clock.instant());
        elders.saveAndFlush(elder); // 버전을 올려 응답에 새 version을 담는다
        return view(elder);
    }

    private void apply(Elder elder, Basic basic, List<ConditionInput> conditions,
                       List<MedicationInput> medications, List<LocalTime> checkTimes) {
        if (basic != null) {
            elder.changeBasic(basic.displayName().strip(), basic.birthYear(), blankToNull(basic.relationship()),
                    blankToNull(basic.guardianContact()), blankToNull(basic.lifeMemo()));
        }
        if (conditions != null) {
            elder.replaceConditions(validConditions(conditions));
        }
        if (medications != null) {
            elder.replaceMedications(validMedications(medications));
        }
        if (checkTimes != null) {
            elder.replaceCheckTimes(validCheckTimes(checkTimes));
        }
    }

    private List<ElderCondition> validConditions(List<ConditionInput> input) {
        var seen = new HashSet<String>();
        for (ConditionInput c : input) {
            if (!seen.add(c.conditionId())) {
                throw invalid("conditions", "같은 질병을 두 번 선택했습니다: " + c.conditionId());
            }
            if (OTHER_CONDITION.equals(c.conditionId()) && blankToNull(c.memo()) == null) {
                throw invalid("conditions", "기타 질병은 이름을 적어 주세요.");
            }
        }
        // TODO(catalog): condition-rules.json이 생기면 등록된 conditionId인지 확인한다
        return input.stream()
                .map(c -> new ElderCondition(c.conditionId(),
                        OTHER_CONDITION.equals(c.conditionId()) ? c.memo().strip() : null))
                .toList();
    }

    private List<ElderMedication> validMedications(List<MedicationInput> input) {
        if (input.size() > MAX_MEDICATIONS) {
            throw invalid("medications", "약은 " + MAX_MEDICATIONS + "개까지 등록할 수 있습니다.");
        }
        return input.stream().map(m -> {
            LocalTime[] times = m.doseTimes().stream().map(ElderService::toMinute).sorted().distinct()
                    .toArray(LocalTime[]::new);
            if (times.length != m.doseTimes().size()) {
                throw invalid("medications", "같은 복용 시각이 두 번 들어 있습니다: " + m.name());
            }
            return new ElderMedication(m.name().strip(), times);
        }).toList();
    }

    private List<LocalTime> validCheckTimes(List<LocalTime> input) {
        List<LocalTime> times = input.stream().map(ElderService::toMinute).sorted().toList();
        if (times.size() > maxCheckTimes) {
            throw invalid("checkTimes", "안부 시간은 하루 " + maxCheckTimes + "번까지입니다.");
        }
        for (int i = 0; i < times.size(); i++) {
            for (int j = i + 1; j < times.size(); j++) {
                long gap = Math.abs(Duration.between(times.get(i), times.get(j)).toMinutes());
                long circular = Math.min(gap, 24 * 60 - gap); // 23:30과 00:10도 가까운 시간이다
                if (circular < minCheckIntervalMinutes) {
                    throw invalid("checkTimes", "안부 시간은 " + minCheckIntervalMinutes + "분 이상 떨어져야 합니다.");
                }
            }
        }
        return times;
    }

    private ElderResponse view(Elder e) {
        Basic basic = new Basic(e.getDisplayName(), e.getBirthYear(), e.getRelationship(),
                e.getGuardianContact(), e.getLifeMemo());
        List<ConditionInput> conditions = e.getConditions().stream()
                .map(c -> new ConditionInput(c.conditionId(), c.memo())).toList();
        List<MedicationView> medications = e.getMedications().stream()
                .map(m -> new MedicationView(m.name(), Arrays.asList(m.doseTimes()))).toList();
        return new ElderResponse(e.getId(), basic, e.getTimezone(), e.getStatus(), conditions, medications,
                e.getCheckTimes(), consents.activeFor(e.getId()), e.getActiveQuestionConfigId(),
                questionConfigs.needsValidation(e), e.getVersion(), e.getCreatedAt(), e.getUpdatedAt());
    }

    /** 초 · 나노초는 버리고 분 단위로 저장한다. */
    private static LocalTime toMinute(LocalTime t) {
        return t.withSecond(0).withNano(0);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static ApiException invalid(String field, String message) {
        return ApiException.rule("ELDER_INVALID", message, Map.of("field", field));
    }
}
