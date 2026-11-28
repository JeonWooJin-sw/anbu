// 서버 호출 공통 부분. API 함수(client.ts)는 모두 request()를 거친다.
// 주소는 계약의 /api 경로 그대로다. 로컬에서는 Vite가, 배포에서는 CloudFront가 백엔드로 넘긴다.
import type { paths } from './generated/schema';

/** 서버 오류 코드 (03 §1.2) + 서버에 닿지 못했을 때의 NETWORK. 화면 문구는 이 값만 보고 정한다. */
export const ErrorCode = {
  VALIDATION_FAILED: 'VALIDATION_FAILED',
  UNAUTHORIZED: 'UNAUTHORIZED',
  LINK_CODE_INVALID: 'LINK_CODE_INVALID',
  SESSION_ENDED: 'SESSION_ENDED',
  /** 나중에 받기를 이미 했음. details.remindAt에 첫 예약 시각 (계약 #95) */
  ALREADY_POSTPONED: 'ALREADY_POSTPONED',
  TOO_MANY_ATTEMPTS: 'TOO_MANY_ATTEMPTS',
  TRY_AGAIN: 'TRY_AGAIN',
  NETWORK: 'NETWORK',
} as const;

/** 서버가 실패로 답했거나 서버에 닿지 못했을 때 던지는 오류 */
export class ApiError extends Error {
  readonly status: number; // HTTP 상태. 서버에 닿지 못했으면 0
  readonly code: string; // ErrorCode 값. 정해지지 않은 코드면 서버가 준 그대로, 본문이 없으면 HTTP_{status}
  readonly details: Record<string, unknown>;

  constructor(status: number, code: string, details: Record<string, unknown> = {}) {
    super(code);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

type Method = 'GET' | 'POST' | 'PUT';

interface RequestOptions {
  /** 객체면 JSON으로, FormData면 multipart로 보낸다 */
  body?: unknown;
  /** 있으면 Authorization: Bearer 헤더로 보낸다 */
  token?: string | null;
  signal?: AbortSignal;
}

export async function request<T>(
  method: Method,
  path: string,
  { body, token, signal }: RequestOptions = {},
): Promise<T> {
  const headers: Record<string, string> = {};
  let payload: BodyInit | undefined;
  if (body instanceof FormData) {
    payload = body; // Content-Type(경계 값 포함)은 브라우저가 붙인다
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  if (token) headers.Authorization = `Bearer ${token}`;

  let res: Response;
  try {
    res = await fetch(path, { method, headers, body: payload, signal });
  } catch (e) {
    if (e instanceof DOMException && e.name === 'AbortError') throw e;
    throw new ApiError(0, ErrorCode.NETWORK);
  }

  const data: unknown = await res.json().catch(() => null);
  if (!res.ok) throw toApiError(res.status, data);
  return data as T;
}

/** 오류 본문 { error: { code, details } } (03 §1.2)을 ApiError로 바꾼다 */
function toApiError(status: number, data: unknown): ApiError {
  const err = isObject(data) && isObject(data.error) ? data.error : null;
  const code = err && typeof err.code === 'string' ? err.code : `HTTP_${status}`;
  const details = err && isObject(err.details) ? err.details : {};
  return new ApiError(status, code, details);
}

function isObject(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null;
}

// ── 계약 타입 도우미 ─────────────────────────────────────────────────
// 주소 · 요청 · 응답을 모두 계약(openapi.yaml)의 경로 이름으로 꺼낸다.
// 계약에 없는 경로나 오타는 pnpm check에서 타입 오류가 난다.
export type Path = keyof paths;

/** 경로 안의 {이름} 자리 목록. 예) '…/elders/{elderId}/settings' → 'elderId' */
type ParamNames<S extends string> = S extends `${string}{${infer N}}${infer Rest}`
  ? N | ParamNames<Rest>
  : never;

/**
 * 계약에 있는 경로만 받아 실제 주소를 만든다. {이름} 자리는 params 값으로 채운다.
 * 예) apiPath(경로, { elderId }) — 자리가 있으면 params가 필수, 없으면 넘기지 않는다.
 */
export function apiPath<P extends Path>(
  path: P,
  ...[params]: [ParamNames<P>] extends [never] ? [] : [Record<ParamNames<P>, string>]
): string {
  const values: Record<string, string> = params ?? {};
  return path.replace(/\{(\w+)\}/g, (_, name: string) => encodeURIComponent(values[name] ?? ''));
}

type Op<P extends Path, M extends string> = M extends keyof paths[P]
  ? NonNullable<paths[P][M]>
  : never;

/** 요청 본문 타입. 예) JsonBody<로그인 경로, 'post'> */
export type JsonBody<P extends Path, M extends string> =
  Op<P, M> extends { requestBody: { content: { 'application/json': infer B } } } ? B : never;

/** 응답 본문 타입. 예) JsonResponse<로그인 경로, 'post', 200> */
export type JsonResponse<P extends Path, M extends string, S extends number> =
  Op<P, M> extends { responses: infer R }
    ? S extends keyof R
      ? R[S] extends { content: { 'application/json': infer B } }
        ? B
        : never
      : never
    : never;
