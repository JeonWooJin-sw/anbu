// 질문 구성 계산 (03-spec §2). 실제 질문 문장은 서버(AI)가 만들고, 화면은 구성만 보여 준다.
import { Category, Disease as DISEASE } from '../api/generated/enums';
import type { Disease, SetupDraft } from './draft';

/** 기본 6개 — 화면 이름은 목업 그대로 */
export const BASE_QUESTIONS = [
  { category: Category.SLEEP, label: '잠', icon: 'moon-stars-fill' },
  { category: Category.MEAL, label: '식사', icon: 'bowl-food-fill' },
  { category: Category.PAIN, label: '몸', icon: 'person-simple-walk-fill' },
  { category: Category.MEDICATION, label: '약', icon: 'pill-fill' },
  { category: Category.MOOD, label: '기분', icon: 'smiley-fill' },
  { category: Category.MEMORY, label: '기억', icon: 'brain-fill' },
] as const;

/** 병마다 붙는 질문 — 03-spec §2 지병별 기본 문장 */
export const DISEASE_QUESTION: Record<Disease, { label: string; question: string }> = {
  [DISEASE.HYPERTENSION]: { label: '고혈압', question: '오늘 혈압은 재 보셨어요?' },
  [DISEASE.DIABETES]: { label: '당뇨', question: '오늘 혈당을 재 보셨거나 기운이 빠지지는 않으셨어요?' },
  [DISEASE.ARTHRITIS]: { label: '관절염', question: '오늘 무릎이나 관절이 붓거나 쑤시지는 않으세요?' },
};

export const MAX_CUSTOM_QUESTIONS = 5;
export const MAX_CUSTOM_LENGTH = 40; // 목업 G-07b

/** 전체 질문 수 = 기본 6 + 병 수 + 직접 질문 수 (03-spec §2) */
export const totalQuestions = (d: Pick<SetupDraft, 'diseases' | 'customQuestions'>) =>
  BASE_QUESTIONS.length + d.diseases.length + d.customQuestions.length;

/** 걸리는 시간(분): 목업의 "8개 · 약 4분" 기준, 질문 하나에 30초 */
export const estimateMinutes = (total: number) => Math.ceil(total / 2);
