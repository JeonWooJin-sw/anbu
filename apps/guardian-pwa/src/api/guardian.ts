// 보호자 앱이 부르는 API (03 §3, §4, §7). 11/22 흐름에 필요한 것만 둔다.
import { ApiError, ErrorCode, request, type JsonBody, type JsonResponse } from './http';
import { storedValue } from './storage';

/** 로그인 토큰. 7일 동안 쓰고, 만료되면 서버가 401을 준다 (03 §1.1) */
export const accessToken = storedValue('anbu.guardian.accessToken');

export type SignUpBody = JsonBody<'/api/guardian/signup', 'post'>;
export type LoginBody = JsonBody<'/api/guardian/login', 'post'>;
export type RegisterElderBody = JsonBody<'/api/guardian/elders', 'post'>;
export type SaveSettingsBody = JsonBody<'/api/guardian/elders/{elderId}/settings', 'put'>;

export type SignUpResult = JsonResponse<'/api/guardian/signup', 'post', 201>;
export type LoginResult = JsonResponse<'/api/guardian/login', 'post', 200>;
export type RegisterElderResult = JsonResponse<'/api/guardian/elders', 'post', 201>;
export type ElderList = JsonResponse<'/api/guardian/elders', 'get', 200>;
export type ElderSettings = JsonResponse<'/api/guardian/elders/{elderId}/settings', 'get', 200>;
export type SaveSettingsResult = JsonResponse<'/api/guardian/elders/{elderId}/settings', 'put', 200>;
export type RingNowResult = JsonResponse<'/api/guardian/elders/{elderId}/sessions/ring-now', 'post', 201>;
export type CheckResult = JsonResponse<'/api/guardian/elders/{elderId}/checks', 'get', 200>;

const elderPath = (elderId: string) => `/api/guardian/elders/${encodeURIComponent(elderId)}`;

/** 토큰을 붙여 부른다. 401이면 저장된 토큰을 지운다 → 화면은 로그인으로 보낸다 */
async function authed<T>(method: 'GET' | 'POST' | 'PUT', path: string, body?: unknown): Promise<T> {
  try {
    return await request<T>(method, path, { body, token: accessToken.get() });
  } catch (e) {
    if (e instanceof ApiError && e.code === ErrorCode.UNAUTHORIZED) accessToken.clear();
    throw e;
  }
}

export const guardianApi = {
  /** 1. 회원가입 */
  signUp: (body: SignUpBody) => request<SignUpResult>('POST', '/api/guardian/signup', { body }),

  /** 2. 로그인 — 성공하면 토큰을 저장한다 */
  async login(body: LoginBody): Promise<LoginResult> {
    const res = await request<LoginResult>('POST', '/api/guardian/login', { body });
    accessToken.set(res.accessToken);
    return res;
  },

  logout: () => accessToken.clear(),

  /** 3. 고령자 등록 → elderId와 6자리 연결 번호 */
  registerElder: (body: RegisterElderBody) =>
    authed<RegisterElderResult>('POST', '/api/guardian/elders', body),

  /** 4. 고령자 목록 (로그인 뒤 elderId를 다시 찾을 때) */
  listElders: () => authed<ElderList>('GET', '/api/guardian/elders'),

  /** 5. 안부 설정 조회 (미연결이면 연결 번호 포함) */
  getSettings: (elderId: string) => authed<ElderSettings>('GET', `${elderPath(elderId)}/settings`),

  /** 6. 안부 설정 저장 */
  saveSettings: (elderId: string, body: SaveSettingsBody) =>
    authed<SaveSettingsResult>('PUT', `${elderPath(elderId)}/settings`, body),

  /** 9. 지금 안부 보내기 (본문 없음) */
  ringNow: (elderId: string) =>
    authed<RingNowResult>('POST', `${elderPath(elderId)}/sessions/ring-now`),

  /** 15. 그날 안부 결과 (date: YYYY-MM-DD, 한국 날짜) */
  getCheckResult: (elderId: string, date: string) =>
    authed<CheckResult>('GET', `${elderPath(elderId)}/checks?date=${encodeURIComponent(date)}`),
};
