package com.anbu.schedule.api;

/**
 * 질문별 · 세션 판정 (03 §4.1 `judge`, 결정 #38).
 *
 * <p>음성 대화가 위험 발언 즉시와 통화 종료 때 부른다. 결과는 돌려주기만 하고, 저장은 음성 대화가 한다.
 * 위험(R-01)과 누적 주의(R-20~22)면 보호자에게 알린다. 알림이 실패해도 판정 결과는 그대로 돌려준다.
 * 같은 입력에는 항상 같은 결과가 나온다 (NFR-05).
 */
public interface JudgeApi {

    Judgement judge(JudgeRequest request);
}
