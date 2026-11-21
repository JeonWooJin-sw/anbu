// 고령자 앱이 부르는 API (03 §3, §5). 11/22 흐름에 필요한 것만 둔다.
import { request, type JsonResponse } from './http';
import { storedValue } from './storage';

/** 기기 토큰. 만료 없음. 연결이 해제되면 서버가 401을 준다 (03 §1.1) */
export const deviceToken = storedValue('anbu.elder.deviceToken');
/** [보호자에게 전화] 버튼에 쓸 번호. 기기 연결 때 받아 저장해 둔다 (03 §3) */
export const guardianPhone = storedValue('anbu.elder.guardianPhone');

export type LinkResult = JsonResponse<'/api/elder/link', 'post', 200>;
export type CurrentSession = JsonResponse<'/api/elder/sessions/current', 'get', 200>;
export type StartResult = JsonResponse<'/api/elder/sessions/{sessionId}/start', 'post', 200>;
export type AnswerResult = JsonResponse<'/api/elder/sessions/{sessionId}/answers', 'post', 200>;
export type EndResult = JsonResponse<'/api/elder/sessions/{sessionId}/end', 'post', 200>;
export type Question = StartResult['question'];

export interface AnswerInput {
  questionNo: number;
  /** 1 = 첫 대답, 2 = 재질문(RETRY) 뒤의 대답 */
  attempt: 1 | 2;
  /** 녹음 파일 (audio/webm) */
  audio: Blob;
}

const sessionPath = (sessionId: string) => `/api/elder/sessions/${encodeURIComponent(sessionId)}`;
const token = () => deviceToken.get();

export const elderApi = {
  /** 7. 기기 연결 — 성공하면 기기 토큰과 보호자 번호를 저장한다 */
  async link(code: string): Promise<LinkResult> {
    const res = await request<LinkResult>('POST', '/api/elder/link', { body: { code } });
    deviceToken.set(res.deviceToken);
    guardianPhone.set(res.guardianPhone);
    return res;
  },

  /** 11. 현재 세션 — 오늘 열린 세션이 없으면 sessionId가 null */
  getCurrentSession: () =>
    request<CurrentSession>('GET', '/api/elder/sessions/current', { token: token() }),

  /** 12. 통화 시작 → 전체 질문 수와 첫 질문 */
  start: (sessionId: string) =>
    request<StartResult>('POST', `${sessionPath(sessionId)}/start`, { token: token() }),

  /** 13. 대답 제출 → next(QUESTION·RETRY·END), notice, 다음 질문 */
  submitAnswer(sessionId: string, { questionNo, attempt, audio }: AnswerInput) {
    const form = new FormData();
    form.append('questionNo', String(questionNo));
    form.append('attempt', String(attempt));
    form.append('audio', audio, 'answer.webm');
    return request<AnswerResult>('POST', `${sessionPath(sessionId)}/answers`, {
      body: form,
      token: token(),
    });
  },

  /** 14. 대화 종료 (closedByUser: 닫기 버튼으로 중간에 끝냈으면 true) */
  end: (sessionId: string, closedByUser: boolean) =>
    request<EndResult>('POST', `${sessionPath(sessionId)}/end`, {
      body: { closedByUser },
      token: token(),
    }),
};
