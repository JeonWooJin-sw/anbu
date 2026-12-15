// 보호자 앱이 부르는 API (03 §3, §4, §7). 11/22 흐름에 필요한 것만 둔다.
// API 주소는 이 파일에만 둔다. 주소는 apiPath()로 만들어 계약에 있는 경로인지 타입으로 검사한다.
import { ApiError, ErrorCode, apiPath, request, type JsonBody, type JsonResponse } from './http';
import { storedValue } from './storage';

/** 로그인 토큰. 7일 동안 쓰고, 만료되면 서버가 401을 준다 (03 §1.1) */
export const accessToken = storedValue('anbu.guardian.accessToken');

const SIGN_UP = '/api/guardian/signup';
const LOGIN = '/api/guardian/login';
const ELDERS = '/api/guardian/elders';
const SETTINGS = '/api/guardian/elders/{elderId}/settings';
const RING_NOW = '/api/guardian/elders/{elderId}/sessions/ring-now';
const CHECKS = '/api/guardian/elders/{elderId}/checks';
const HISTORY = '/api/guardian/elders/{elderId}/checks/history';
const WRONG_RESULT = '/api/guardian/elders/{elderId}/checks/{date}/answers/{questionNo}/wrong-result';
const PUSH = '/api/push/subscriptions';

export type SignUpBody = JsonBody<typeof SIGN_UP, 'post'>;
export type LoginBody = JsonBody<typeof LOGIN, 'post'>;
export type RegisterElderBody = JsonBody<typeof ELDERS, 'post'>;
export type SaveSettingsBody = JsonBody<typeof SETTINGS, 'put'>;
export type PushSubscriptionBody = JsonBody<typeof PUSH, 'post'>;

export type SignUpResult = JsonResponse<typeof SIGN_UP, 'post', 201>;
export type LoginResult = JsonResponse<typeof LOGIN, 'post', 200>;
export type RegisterElderResult = JsonResponse<typeof ELDERS, 'post', 201>;
export type ElderList = JsonResponse<typeof ELDERS, 'get', 200>;
export type ElderSettings = JsonResponse<typeof SETTINGS, 'get', 200>;
export type SaveSettingsResult = JsonResponse<typeof SETTINGS, 'put', 200>;
export type RingNowResult = JsonResponse<typeof RING_NOW, 'post', 201>;
export type CheckResult = JsonResponse<typeof CHECKS, 'get', 200>;
export type CheckHistory = JsonResponse<typeof HISTORY, 'get', 200>;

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
  signUp: (body: SignUpBody) => request<SignUpResult>('POST', apiPath(SIGN_UP), { body }),

  /** 2. 로그인 — 성공하면 토큰을 저장한다 */
  async login(body: LoginBody): Promise<LoginResult> {
    const res = await request<LoginResult>('POST', apiPath(LOGIN), { body });
    accessToken.set(res.accessToken);
    return res;
  },

  logout: () => accessToken.clear(),

  /** 3. 고령자 등록 → elderId와 6자리 연결 번호 */
  registerElder: (body: RegisterElderBody) => authed<RegisterElderResult>('POST', apiPath(ELDERS), body),

  /** 4. 고령자 목록 (로그인 뒤 elderId를 다시 찾을 때) */
  listElders: () => authed<ElderList>('GET', apiPath(ELDERS)),

  /** 5. 안부 설정 조회 (미연결이면 연결 번호 포함) */
  getSettings: (elderId: string) => authed<ElderSettings>('GET', apiPath(SETTINGS, { elderId })),

  /** 6. 안부 설정 저장 */
  saveSettings: (elderId: string, body: SaveSettingsBody) =>
    authed<SaveSettingsResult>('PUT', apiPath(SETTINGS, { elderId }), body),

  /** 9. 지금 안부 보내기 (본문 없음) */
  ringNow: (elderId: string) => authed<RingNowResult>('POST', apiPath(RING_NOW, { elderId })),

  /** 8. 푸시 구독 등록 — 알림을 허용한 뒤 부른다 (push.ts) */
  subscribePush: (body: PushSubscriptionBody) => authed<unknown>('POST', apiPath(PUSH), body),

  /** 15. 그날 안부 결과 (date: YYYY-MM-DD, 한국 날짜) */
  getCheckResult: (elderId: string, date: string) =>
    authed<CheckResult>('GET', `${apiPath(CHECKS, { elderId })}?date=${encodeURIComponent(date)}`),

  /** 16. 기간별 안부 이력 (from · to: YYYY-MM-DD, 한국 날짜, 양끝 포함). 안부가 없던 날은 빠진다 */
  getCheckHistory: (elderId: string, from: string, to: string) =>
    authed<CheckHistory>(
      'GET',
      `${apiPath(HISTORY, { elderId })}?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`,
    ),

  /** 질문별 판정 틀림 표시 (KPI 분류 오류 비율, 본문 없음). date: YYYY-MM-DD, 한국 날짜 */
  markWrongResult: (elderId: string, date: string, questionNo: number) =>
    authed<unknown>('PUT', apiPath(WRONG_RESULT, { elderId, date, questionNo: String(questionNo) })),
};
