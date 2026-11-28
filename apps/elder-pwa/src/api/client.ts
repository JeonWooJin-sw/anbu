// 고령자 앱이 부르는 API (03 §3, §5). 11/22 흐름에 필요한 것만 둔다.
// API 주소는 이 파일에만 둔다. 주소는 apiPath()로 만들어 계약에 있는 경로인지 타입으로 검사한다.
import { apiPath, request, type JsonBody, type JsonResponse } from './http';
import { storedValue } from './storage';

/** 기기 토큰. 만료 없음. 연결이 해제되면 서버가 401을 준다 (03 §1.1) */
export const deviceToken = storedValue('anbu.elder.deviceToken');
/** [보호자에게 전화] 버튼에 쓸 번호. 기기 연결 때 받아 저장해 둔다 (03 §3) */
export const guardianPhone = storedValue('anbu.elder.guardianPhone');

const LINK = '/api/elder/link';
const CURRENT = '/api/elder/sessions/current';
const START = '/api/elder/sessions/{sessionId}/start';
const ANSWERS = '/api/elder/sessions/{sessionId}/answers';
const END = '/api/elder/sessions/{sessionId}/end';
const PUSH = '/api/push/subscriptions';
const POSTPONE = '/api/elder/sessions/{sessionId}/postpone';

export type LinkResult = JsonResponse<typeof LINK, 'post', 200>;
export type CurrentSession = JsonResponse<typeof CURRENT, 'get', 200>;
export type StartResult = JsonResponse<typeof START, 'post', 200>;
export type AnswerResult = JsonResponse<typeof ANSWERS, 'post', 200>;
export type EndResult = JsonResponse<typeof END, 'post', 200>;
export type PushSubscriptionBody = JsonBody<typeof PUSH, 'post'>;
export type PostponeResult = JsonResponse<typeof POSTPONE, 'post', 200>;
export type Question = StartResult['question'];

export interface AnswerInput {
  questionNo: number;
  /** 1 = 첫 대답, 2 = 재질문(RETRY) 뒤의 대답 */
  attempt: 1 | 2;
  /** 녹음 파일 (audio/webm) */
  audio: Blob;
  /** 말 끝 감지가 말소리를 듣지 못하고 보냈으면 true. 서버가 전사 없이 재질문한다 (#121) */
  noSpeech?: boolean;
}

const token = () => deviceToken.get();

export const elderApi = {
  /** 7. 기기 연결 — 성공하면 기기 토큰과 보호자 번호를 저장한다 */
  async link(code: string): Promise<LinkResult> {
    const res = await request<LinkResult>('POST', apiPath(LINK), { body: { code } });
    deviceToken.set(res.deviceToken);
    guardianPhone.set(res.guardianPhone);
    return res;
  },

  /** 8. 푸시 구독 등록 — 이 기기의 구독을 고령자 것으로 저장한다 (03 §4.2) */
  subscribePush: (body: PushSubscriptionBody) => request<unknown>('POST', apiPath(PUSH), { body, token: token() }),

  /** 11. 현재 세션 — 오늘 열린 세션이 없으면 sessionId가 null */
  getCurrentSession: () => request<CurrentSession>('GET', apiPath(CURRENT), { token: token() }),

  /** 12. 통화 시작 → 전체 질문 수와 첫 질문 */
  start: (sessionId: string) =>
    request<StartResult>('POST', apiPath(START, { sessionId }), { token: token() }),

  /** 10. 나중에 받기 → 다시 알릴 시각. 세션당 1회, 두 번째는 409 ALREADY_POSTPONED (03 §4.2) */
  postpone: (sessionId: string) =>
    request<PostponeResult>('POST', apiPath(POSTPONE, { sessionId }), { token: token() }),

  /** 13. 대답 제출 → next(QUESTION · RETRY · END), notice, 다음 질문. signal로 닫기 때 끊는다 */
  submitAnswer(sessionId: string, { questionNo, attempt, audio, noSpeech }: AnswerInput, signal?: AbortSignal) {
    const form = new FormData();
    form.append('questionNo', String(questionNo));
    form.append('attempt', String(attempt));
    form.append('audio', audio, 'answer.webm');
    if (noSpeech) form.append('noSpeech', 'true');
    return request<AnswerResult>('POST', apiPath(ANSWERS, { sessionId }), {
      body: form,
      token: token(),
      signal,
    });
  },

  /** 14. 대화 종료 (closedByUser: 닫기 버튼으로 중간에 끝냈으면 true) */
  end: (sessionId: string, closedByUser: boolean) =>
    request<EndResult>('POST', apiPath(END, { sessionId }), {
      body: { closedByUser },
      token: token(),
    }),
};
