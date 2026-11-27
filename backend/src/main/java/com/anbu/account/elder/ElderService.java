package com.anbu.account.elder;

import com.anbu.account.api.ElderCallTimeChanged;
import com.anbu.account.auth.CurrentGuardian;
import com.anbu.account.auth.Tokens;
import com.anbu.account.elder.ElderDtos.ElderListResponse;
import com.anbu.account.elder.ElderDtos.ElderSettingsResponse;
import com.anbu.account.elder.ElderDtos.ElderSummary;
import com.anbu.account.elder.ElderDtos.LinkDeviceResponse;
import com.anbu.account.elder.ElderDtos.RegisterElderRequest;
import com.anbu.account.elder.ElderDtos.RegisterElderResponse;
import com.anbu.account.elder.ElderDtos.SaveSettingsRequest;
import com.anbu.account.elder.ElderDtos.SaveSettingsResponse;
import com.anbu.common.ApiException;
import com.anbu.common.ErrorCode;
import com.anbu.common.contract.SessionResult;
import com.anbu.common.contract.SessionStatus;
import com.anbu.dialog.api.DialogApi;
import com.anbu.dialog.api.SessionRecord;
import com.anbu.summary.api.Summary;
import com.anbu.summary.api.SummaryApi;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 계정 관리 모듈 중 고령자 등록 · 목록 · 안부 설정 · 기기 연결 (03 §3). */
@Service
class ElderService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final ElderRepository elders;
    private final CurrentGuardian currentGuardian;
    private final LinkAttemptLimiter limiter;
    private final DialogApi dialog;
    private final SummaryApi summaryApi;
    private final Clock clock;
    private final Duration codeTtl;
    private final ApplicationEventPublisher events;

    ElderService(ElderRepository elders, CurrentGuardian currentGuardian, LinkAttemptLimiter limiter,
                 DialogApi dialog, SummaryApi summaryApi, Clock clock,
                 @Value("${anbu.link.code-ttl}") Duration codeTtl, ApplicationEventPublisher events) {
        this.elders = elders;
        this.currentGuardian = currentGuardian;
        this.limiter = limiter;
        this.dialog = dialog;
        this.summaryApi = summaryApi;
        this.clock = clock;
        this.codeTtl = codeTtl;
        this.events = events;
    }

    @Transactional(readOnly = true)
    ElderListResponse list() {
        UUID guardianId = currentGuardian.id();
        LocalDate today = LocalDate.ofInstant(clock.instant(), SEOUL);
        List<ElderSummary> items = elders.findAllByGuardianIdOrderByCreatedAtAsc(guardianId).stream()
                .map(elder -> toSummary(elder, dialog.getLastSessionOn(elder.getId(), today)))
                .toList();
        return new ElderListResponse(items);
    }

    @Transactional
    RegisterElderResponse register(RegisterElderRequest req) {
        Instant now = clock.instant();
        Elder elder = Elder.register(UUID.randomUUID(), currentGuardian.id(), req.name().strip(),
                req.guardianPhone(), distinct(req.diseases()), now);
        issueLinkCode(elder, now);
        elders.save(elder);
        return new RegisterElderResponse(elder.getId(), elder.getLinkCode());
    }

    /** 아직 연결 전인데 번호가 만료됐으면 새 번호를 내려 준다 (03 §1.1). */
    @Transactional
    ElderSettingsResponse getSettings(UUID elderId) {
        Elder elder = owned(elderId);
        Instant now = clock.instant();
        if (!elder.isLinked() && !elder.hasValidLinkCode(now)) {
            issueLinkCode(elder, now);
        }
        LocalTime t = elder.getCallTime();
        return new ElderSettingsResponse(elder.getId(), elder.getDisplayName(), elder.getGuardianPhone(),
                elder.getDiseases(), elder.getMedications(), t == null ? null : format(t),
                elder.getCustomQuestions(), elder.totalQuestions(), elder.isLinked(),
                elder.isLinked() ? null : elder.getLinkCode());
    }

    @Transactional
    SaveSettingsResponse saveSettings(UUID elderId, SaveSettingsRequest req) {
        Elder elder = owned(elderId);
        LocalTime callTime = LocalTime.parse(req.callTime());
        elder.changeSettings(callTime, req.guardianPhone(),
                req.diseases() == null ? null : distinct(req.diseases()),
                req.medications() == null ? null : strip(req.medications()),
                strip(req.customQuestions()), clock.instant());
        events.publishEvent(new ElderCallTimeChanged(elderId, callTime));   // 커밋 뒤 일정·알림이 매일 스케줄을 맞춘다
        return new SaveSettingsResponse(format(callTime), elder.totalQuestions());
    }

    @Transactional
    LinkDeviceResponse link(String code, String ip) {
        if (limiter.isBlocked(ip)) {
            throw new ApiException(ErrorCode.TOO_MANY_ATTEMPTS, "too many wrong link codes");
        }
        Instant now = clock.instant();
        Elder elder = elders.findByValidLinkCodeForUpdate(code, now).orElse(null);
        if (elder == null) {
            limiter.recordFailure(ip);
            throw new ApiException(ErrorCode.LINK_CODE_INVALID, "link code invalid or expired");
        }
        String token = Tokens.newToken();
        elder.link(Tokens.hash(token), now);
        return new LinkDeviceResponse(token, elder.getGuardianPhone(), elder.getId());
    }

    /** 본인 고령자만 (NFR-10). 남의 고령자도 없는 것처럼 404. 앱이 나눠 처리할 일이 없어 오류 코드는 두지 않는다. */
    private Elder owned(UUID elderId) {
        return elders.findByIdAndGuardianId(elderId, currentGuardian.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /** 지금 유효한 번호와 겹치지 않게 만든다. 6자리라 겹칠 일은 드물다. */
    private void issueLinkCode(Elder elder, Instant now) {
        for (int i = 0; i < 10; i++) {
            String code = "%06d".formatted(RANDOM.nextInt(1_000_000));
            if (!elders.existsByLinkCodeAndLinkCodeExpiresAtAfter(code, now)) {
                elder.issueLinkCode(code, now.plus(codeTtl));
                return;
            }
        }
        throw new IllegalStateException("could not issue a unique link code");
    }

    /** 오늘 한 줄은 그 세션의 요약이 있을 때만 채운다. 요약은 세션 종료 뒤 비동기로 만들어져 잠시 비어 있을 수 있다. */
    private ElderSummary toSummary(Elder elder, Optional<SessionRecord> session) {
        SessionStatus todayStatus = session.map(SessionRecord::status).orElse(SessionStatus.WAITING);
        SessionResult todayResult = session.map(SessionRecord::result).orElse(null);
        String todayOneLine = session.flatMap(s -> summaryApi.getSummary(s.sessionId()))
                .map(Summary::oneLine).orElse(null);
        LocalTime callTime = elder.getCallTime();
        return new ElderSummary(elder.getId(), elder.getDisplayName(), elder.isLinked(),
                callTime == null ? null : format(callTime), todayStatus, todayResult, todayOneLine);
    }

    private static String format(LocalTime t) {
        return "%02d:%02d".formatted(t.getHour(), t.getMinute());
    }

    private static <T> List<T> distinct(List<T> list) {
        return list.stream().distinct().toList();
    }

    private static List<String> strip(List<String> list) {
        return list.stream().map(String::strip).toList();
    }
}
