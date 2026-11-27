package com.anbu.schedule.push;

/** 푸시 구독의 주인. DB `push_subscriptions.owner_type` 값 (공용 계약에는 없는 내부 값). */
enum PushOwnerType {
    ELDER,
    GUARDIAN
}
