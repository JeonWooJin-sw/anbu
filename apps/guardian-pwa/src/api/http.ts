// 서버 호출 공통 부분. 모든 API 함수는 request()를 거친다.
// 주소는 '/api/...'로 시작한다. 로컬에서는 Vite가, 배포에서는 CloudFront가 백엔드로 넘긴다.
import type { paths } from './schema';

/** 서버 오류 코드 (03 §1.2) + 서버에 닿지 못했을 때의 NETWORK. 화면 문구는 이 값만 보고 정한다. */
export const ErrorCode = {
  VALIDATION_FAILED: 'VALIDATION_FAILED',
  UNAUTHORIZED: 'UNAUTHORIZED',
  LINK_CODE_INVALID: 'LINK_CODE_INVALID',
  SESSION_ENDED: 'SESSION_ENDED',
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

// ── 계약 타입에서 요청·응답 모양을 꺼내는 도우미 ──────────────────────────
type Path = keyof paths;
type Op<P extends Path, M extends string> = M extends keyof paths[P]
  ? NonNullable<paths[P][M]>
  : never;

/** 요청 본문 타입. 예) JsonBody<'/api/guardian/login', 'post'> */
export type JsonBody<P extends Path, M extends string> =
  Op<P, M> extends { requestBody: { content: { 'application/json': infer B } } } ? B : never;

/** 응답 본문 타입. 예) JsonResponse<'/api/guardian/login', 'post', 200> */
export type JsonResponse<P extends Path, M extends string, S extends number> =
  Op<P, M> extends { responses: infer R }
    ? S extends keyof R
      ? R[S] extends { content: { 'application/json': infer B } }
        ? B
        : never
      : never
    : never;
