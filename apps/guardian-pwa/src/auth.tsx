// 로그인 상태 확인과 오류 문구.
import { Navigate, Outlet, useLocation } from 'react-router';
import { accessToken } from './api/client';
import { ApiError, ErrorCode } from './api/http';

/** 로그인해야 볼 수 있는 화면들을 감싼다. 토큰이 없으면 로그인 화면으로 보낸다 */
export function RequireAuth() {
  const location = useLocation();
  if (!accessToken.get()) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <Outlet />;
}

/** 이메일 형식: 글자@글자.글자, 공백 없음 (계약 format: email). 최종 검사는 서버가 한다 */
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
export const isEmail = (value: string) => EMAIL.test(value.trim());

/** 이메일 칸 아래 안내: 입력 중이고 형식이 틀리면 문구, 아니면 null */
export const emailError = (value: string) =>
  value.trim() && !isEmail(value) ? '이메일 형식으로 입력해 주세요 (예: minji@example.com)' : null;

/** 401이면 토큰은 이미 지워졌다 (api/client.ts). 화면은 이 값으로 로그인 화면으로 보낸다 */
export const isUnauthorized = (e: unknown) => e instanceof ApiError && e.code === ErrorCode.UNAUTHORIZED;

/** 서버 오류 → 화면 문구. 서버 message는 개발자용이라 화면에 쓰지 않는다 (03 §1.2) */
export function errorMessage(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.code === ErrorCode.NETWORK) return '인터넷 연결을 확인해 주세요.';
    if (e.code === ErrorCode.VALIDATION_FAILED) return '입력한 내용을 다시 확인해 주세요.';
    if (e.code === ErrorCode.UNAUTHORIZED) return '다시 로그인해 주세요.';
  }
  return '잠시 후 다시 시도해 주세요.';
}
