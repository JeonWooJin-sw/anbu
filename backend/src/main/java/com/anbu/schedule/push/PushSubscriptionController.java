package com.anbu.schedule.push;

import com.anbu.account.api.AccountApi;
import com.anbu.common.ApiException;
import com.anbu.schedule.push.PushSubscriptionDtos.SubscribeRequest;
import com.anbu.schedule.push.PushSubscriptionDtos.SubscribeResponse;
import jakarta.validation.Valid;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 03-spec §4.2 API 8 푸시 구독 등록. 경로 앞의 /api는 context-path.
 * 기기 토큰이면 고령자, 아니면 보호자 토큰으로 보고 그 사람의 구독으로 저장한다. 둘 다 아니면 401.
 */
@RestController
class PushSubscriptionController {

    private static final String BEARER = "Bearer ";

    private final AccountApi account;
    private final PushSubscriptionRepository subscriptions;
    private final Clock clock;

    PushSubscriptionController(AccountApi account, PushSubscriptionRepository subscriptions, Clock clock) {
        this.account = account;
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    @PostMapping("/push/subscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    SubscribeResponse subscribe(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody SubscribeRequest request) {
        UUID elderId = elderOf(authorization);
        PushOwnerType ownerType = elderId != null ? PushOwnerType.ELDER : PushOwnerType.GUARDIAN;
        UUID ownerId = elderId != null ? elderId : account.currentGuardianId();   // 보호자 토큰도 아니면 401

        subscriptions.upsert(ownerType, ownerId, request.endpoint(),
                request.keys().p256dh(), request.keys().auth(), clock.instant());
        return new SubscribeResponse(true);
    }

    /** 기기 토큰이면 그 고령자, 아니면 null. */
    private UUID elderOf(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) {
            return null;
        }
        try {
            return account.resolveElder(authorization.substring(BEARER.length()));
        } catch (ApiException e) {
            return null;   // 기기 토큰이 아니다 → 보호자 토큰으로 본다
        }
    }
}
