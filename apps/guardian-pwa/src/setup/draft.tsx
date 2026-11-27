// 설정 1~6단계 동안 입력값을 모아 두는 곳.
// 2/6 [다음]에서 고령자 등록(elderId · 연결 번호를 받음), 6/6 [시작하기]에서 설정 저장에 쓴다.
// 새로고침해도 남도록 sessionStorage에도 저장한다 (탭을 닫으면 지워진다).
// 설정 고치기(/settings/edit)는 저장된 설정으로 채운 초안(initial)을 쓰고, 보관하지 않는다.
// 같은 탭에서 다른 계정으로 로그인하면 이전 계정의 초안(특히 elderId)을 쓰면 안 되므로,
// 초안에 로그인 토큰을 같이 저장해 두고 지금 토큰과 다르면 버린다.
import { createContext, useCallback, useContext, useState, type ReactNode } from 'react';
import { Outlet } from 'react-router';
import { accessToken, type RegisterElderBody } from '../api/client';
import { storedValue } from '../api/storage';

export type Disease = RegisterElderBody['diseases'][number];

export interface SetupDraft {
  name: string;
  guardianPhone: string;
  diseases: Disease[];
  consent: boolean;
  hasMedications: boolean;
  medications: string[];
  callTime: string | null; // 4/6
  customQuestions: string[]; // 5/6
  elderId: string | null; // 2/6 등록 뒤
  linkCode: string | null;
}

const EMPTY: SetupDraft = {
  name: '',
  guardianPhone: '',
  diseases: [],
  consent: false,
  hasMedications: false,
  medications: [],
  callTime: null,
  customQuestions: [],
  elderId: null,
  linkCode: null,
};

/** 지금 보고 있는 고령자. 홈 · 안부 상세에서 쓴다 (로그아웃 전까지 유지) */
export const currentElderId = storedValue('anbu.guardian.elderId');

const KEY = 'anbu.guardian.setupDraft';

/** 보관 형식: 입력값 + 누구의 초안인지(로그인 토큰) */
type Saved = Partial<SetupDraft> & { owner?: string | null };

function load(): SetupDraft {
  try {
    const raw = sessionStorage.getItem(KEY);
    if (!raw) return EMPTY;
    const { owner, ...saved } = JSON.parse(raw) as Saved;
    return owner === accessToken.get() ? { ...EMPTY, ...saved } : EMPTY; // 다른 계정의 초안이면 버린다
  } catch {
    return EMPTY;
  }
}

interface DraftContext {
  draft: SetupDraft;
  update: (patch: Partial<SetupDraft>) => void;
  /** 저장이 끝난 뒤 보관한 입력값을 지운다 */
  discard: () => void;
}

const Ctx = createContext<DraftContext | null>(null);

export function SetupDraftProvider({ children, initial }: { children?: ReactNode; initial?: SetupDraft }) {
  const [draft, setDraft] = useState<SetupDraft>(initial ?? load);

  const update = useCallback((patch: Partial<SetupDraft>) => {
    setDraft((prev) => {
      const next = { ...prev, ...patch };
      if (initial) return next; // 고치기는 보관하지 않는다
      try {
        sessionStorage.setItem(KEY, JSON.stringify({ ...next, owner: accessToken.get() } satisfies Saved));
      } catch {
        // 저장 실패해도 이번 화면에서는 계속 쓸 수 있다
      }
      return next;
    });
  }, [initial]);

  // 지금 보이는 값(draft)은 비우지 않는다. 비우면 단계 보호 규칙(SetupStep)이 이동보다 먼저
  // 1/6으로 돌려보낸다. 설정 화면을 떠나면 이 Provider가 사라지므로 남은 값은 쓰이지 않는다.
  const discard = useCallback(() => {
    try {
      sessionStorage.removeItem(KEY);
    } catch {
      // 무시
    }
  }, []);

  return <Ctx.Provider value={{ draft, update, discard }}>{children ?? <Outlet />}</Ctx.Provider>;
}

export function useSetupDraft(): DraftContext {
  const ctx = useContext(Ctx);
  if (!ctx) throw new Error('SetupDraftProvider 안에서만 쓸 수 있어요');
  return ctx;
}
