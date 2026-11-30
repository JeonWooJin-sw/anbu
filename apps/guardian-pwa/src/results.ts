// 판정 · 질문 종류 → 화면 문구 · 색 · 아이콘. 값은 공용 상수(QuestionResult · Category)만 쓴다.
// 목업의 질문별 문구("드셨어요" 등)는 데이터에 없어서 판정 4가지 고정 문구로 보여 준다.
import type { IconName } from '@anbu/ui';
import { Category, QuestionResult, SessionResult, SessionStatus, UnconfirmedReason } from './api/generated/enums';

/** 판정 표시. tone은 CSS의 data-tone → 공용 토큰 --color-result-* */
export const RESULT_LABEL: Record<QuestionResult, { label: string; tone: 'normal' | 'caution' | 'danger' | 'unconfirmed' }> = {
  [QuestionResult.NORMAL]: { label: '좋아요', tone: 'normal' },
  [QuestionResult.CAUTION]: { label: '살펴봐요', tone: 'caution' },
  // 목업에 없는 값: 빨간 글자 + 경고 아이콘으로 '살펴봐요'와 구분한다
  [QuestionResult.DANGER]: { label: '바로 확인해요', tone: 'danger' },
  [QuestionResult.UNCONFIRMED]: { label: '확인 필요해요', tone: 'unconfirmed' },
};

type Verdict = (typeof RESULT_LABEL)[QuestionResult];

/** 판정 전(통화 진행 중이면 질문별 판정이 null, 03 §8.2) */
const PENDING: Verdict = { label: '확인 중이에요', tone: 'unconfirmed' };

/**
 * 질문별 판정 표시 (03 §9.5 ⑥).
 * UNCONFIRMED는 사유(unconfirmedReason)로 모호 응답('보통이에요')과 인식 실패('확인 필요해요')를 구분한다.
 * 사유가 비어 있는 과거 데이터는 전사 유무로 하위 호환 처리한다.
 * 홈과 안부 상세가 같은 함수를 써서 문구가 갈라지지 않게 한다.
 */
export function answerVerdict(a: {
  result: QuestionResult | null;
  answer: string;
  unconfirmedReason?: UnconfirmedReason | null;
}): Verdict {
  if (a.result === null) return PENDING;
  if (a.result === QuestionResult.UNCONFIRMED) {
    if (a.unconfirmedReason === UnconfirmedReason.AMBIGUOUS) return { label: '보통이에요', tone: 'unconfirmed' };
    if (a.unconfirmedReason === UnconfirmedReason.UNRECOGNIZED) return RESULT_LABEL[QuestionResult.UNCONFIRMED];
    if (a.answer.trim()) return { label: '보통이에요', tone: 'unconfirmed' };
  }
  return RESULT_LABEL[a.result];
}

/** 음성 인식 실패·무발화로 알아듣지 못한 대답인지 여부. 모호·중립 응답(AMBIGUOUS)은 제외한다. */
export function isUnrecognized(a: {
  result: QuestionResult | null;
  answer: string;
  unconfirmedReason?: UnconfirmedReason | null;
}): boolean {
  if (a.result !== QuestionResult.UNCONFIRMED) return false;
  if (a.unconfirmedReason === UnconfirmedReason.UNRECOGNIZED) return true;
  if (a.unconfirmedReason === UnconfirmedReason.AMBIGUOUS) return false;
  return !a.answer.trim();
}

/** 살펴볼 것을 위로: 위험 → 주의 → 미확인 → 정상 → 판정 전 (같으면 원래 순서) */
const SEVERITY: Record<QuestionResult, number> = {
  [QuestionResult.DANGER]: 0,
  [QuestionResult.CAUTION]: 1,
  [QuestionResult.UNCONFIRMED]: 2,
  [QuestionResult.NORMAL]: 3,
};

const rank = (r: QuestionResult | null) => (r === null ? 4 : SEVERITY[r]);

export const bySeverity = <T extends { result: QuestionResult | null }>(items: readonly T[]): T[] =>
  [...items].sort((x, y) => rank(x.result) - rank(y.result));

/** 질문 종류 이름 · 아이콘 (목업 G-10) */
export const CATEGORY_LABEL: Record<Category, { label: string; icon: IconName }> = {
  [Category.SLEEP]: { label: '잠', icon: 'moon-stars-fill' },
  [Category.MEAL]: { label: '식사', icon: 'bowl-food-fill' },
  [Category.PAIN]: { label: '몸 상태', icon: 'person-simple-walk-fill' },
  [Category.MEDICATION]: { label: '약', icon: 'pill-fill' },
  [Category.MOOD]: { label: '기분', icon: 'smiley-fill' },
  [Category.DISEASE]: { label: '병', icon: 'heartbeat-fill' },
  [Category.CUSTOM]: { label: '직접 질문', icon: 'chat-teardrop-text' },
};

/** 날짜 칸 표시 (홈 이번 주 줄 · 기록 달력). 목업 G-11 범례: 완료 · 주의 · 확인 필요 · 부분 완료 */
export type DayMark = { tone: 'done' | 'caution' | 'missed' | 'partial'; label: string };

/** 그날 안부 → 날짜 칸 표시. 아직 끝나지 않았으면(예정 · 진행 중) null */
export function dayMark(day: { status: SessionStatus; result: SessionResult | null }): DayMark | null {
  if (day.status === SessionStatus.NO_ANSWER) return { tone: 'missed', label: '확인 필요' };
  if (day.status !== SessionStatus.COMPLETED && day.status !== SessionStatus.PARTIAL) return null;
  if (day.result === SessionResult.CAUTION || day.result === SessionResult.DANGER) return { tone: 'caution', label: '주의' };
  return day.status === SessionStatus.PARTIAL ? { tone: 'partial', label: '부분 완료' } : { tone: 'done', label: '완료' };
}
