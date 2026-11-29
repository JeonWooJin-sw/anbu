// 자동 생성 파일 — 직접 고치지 마세요. `pnpm gen:api`로 다시 만듭니다.
// 원본: packages/contracts/schemas/common-enums.schema.json

/** 세션 진행 상태 (03-spec.md §1.3) */
export const SessionStatus = {
  WAITING: 'WAITING',
  IN_PROGRESS: 'IN_PROGRESS',
  COMPLETED: 'COMPLETED',
  PARTIAL: 'PARTIAL',
  NO_ANSWER: 'NO_ANSWER',
} as const;
export type SessionStatus = (typeof SessionStatus)[keyof typeof SessionStatus];

/** 세션 판정 결과 (03-spec.md §1.3) */
export const SessionResult = {
  NORMAL: 'NORMAL',
  CAUTION: 'CAUTION',
  DANGER: 'DANGER',
} as const;
export type SessionResult = (typeof SessionResult)[keyof typeof SessionResult];

/** 질문별 판정 결과 (03-spec.md §1.3) */
export const QuestionResult = {
  NORMAL: 'NORMAL',
  CAUTION: 'CAUTION',
  DANGER: 'DANGER',
  UNCONFIRMED: 'UNCONFIRMED',
} as const;
export type QuestionResult = (typeof QuestionResult)[keyof typeof QuestionResult];

/** LLM 응답 분류 (03-spec.md §1.3) */
export const AnswerClassification = {
  POSITIVE: 'POSITIVE',
  NEGATIVE: 'NEGATIVE',
  UNCONFIRMED: 'UNCONFIRMED',
} as const;
export type AnswerClassification = (typeof AnswerClassification)[keyof typeof AnswerClassification];

/** UNCONFIRMED 사유 — 응답이 모호함(AMBIGUOUS) vs 음성·인식 실패(UNRECOGNIZED) */
export const UnconfirmedReason = {
  AMBIGUOUS: 'AMBIGUOUS',
  UNRECOGNIZED: 'UNRECOGNIZED',
} as const;
export type UnconfirmedReason = (typeof UnconfirmedReason)[keyof typeof UnconfirmedReason];

/** 대답 제출 후 다음 동작 (03-spec.md §1.3) */
export const NextAction = {
  QUESTION: 'QUESTION',
  RETRY: 'RETRY',
  END: 'END',
} as const;
export type NextAction = (typeof NextAction)[keyof typeof NextAction];

/** 고령자 등록 지병 코드 3종 (03-spec.md §1.3, 최소 1개 이상 선택) */
export const Disease = {
  HYPERTENSION: 'HYPERTENSION',
  DIABETES: 'DIABETES',
  ARTHRITIS: 'ARTHRITIS',
} as const;
export type Disease = (typeof Disease)[keyof typeof Disease];

/** 질문 카테고리 7종 (03-spec.md §1.3, §2) */
export const Category = {
  SLEEP: 'SLEEP',
  MEAL: 'MEAL',
  PAIN: 'PAIN',
  MEDICATION: 'MEDICATION',
  MOOD: 'MOOD',
  DISEASE: 'DISEASE',
  CUSTOM: 'CUSTOM',
} as const;
export type Category = (typeof Category)[keyof typeof Category];

/** 보호자 알림 종류 코드 (03-spec.md §4.1) */
export const NotificationType = {
  NO_ANSWER: 'NO_ANSWER',
  CAUTION: 'CAUTION',
  DANGER: 'DANGER',
} as const;
export type NotificationType = (typeof NotificationType)[keyof typeof NotificationType];
