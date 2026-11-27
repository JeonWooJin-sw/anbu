package com.anbu.schedule.push;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 03-spec §4.2 API 8 푸시 구독 등록. */
final class PushSubscriptionDtos {

    private PushSubscriptionDtos() {}

    record SubscribeRequest(@NotBlank String endpoint, @NotNull @Valid Keys keys) {}

    record Keys(@NotBlank String p256dh, @NotBlank String auth) {}

    record SubscribeResponse(boolean subscribed) {}
}
