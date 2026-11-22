// E-01 연결 번호 — 보호자 앱에 나온 6자리를 넣으면 기기를 연결한다 (POST /api/elder/link).
// 목업대로 폰의 숫자 키패드를 쓰고, 6자리가 되면 바로 연결한다. 목업의 '2/4'(처음 설정 흐름)는 이번 범위 밖.
import { useEffect, useRef, useState } from 'react';
import { elderApi } from './api/client';
import { ApiError, ErrorCode } from './api/http';

const LENGTH = 6;

/** 연결 실패 → 문구 (03 §3 기기 연결) */
function linkError(e: unknown): string {
  if (e instanceof ApiError) {
    if (e.code === ErrorCode.TOO_MANY_ATTEMPTS) return '여러 번 틀렸어요. 10분 뒤에 다시 넣어 주세요';
    if (e.code === ErrorCode.LINK_CODE_INVALID || e.code === ErrorCode.VALIDATION_FAILED) {
      return '번호가 맞지 않아요. 보호자 앱의 번호를 다시 확인해 주세요';
    }
    if (e.code === ErrorCode.NETWORK) return '인터넷 연결을 확인해 주세요';
  }
  return '잠시 후 다시 넣어 주세요';
}

export function LinkScreen({ onLinked }: { onLinked: () => void }) {
  const input = useRef<HTMLInputElement>(null);
  const [code, setCode] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  // 틀렸으면 다시 넣을 수 있게 키패드를 띄운다. 처리 중에는 입력칸이 막혀 있어서(disabled)
  // catch 안에서 바로 focus하면 안 먹으므로, 막힘이 풀린 뒤(busy=false)에 한다.
  useEffect(() => {
    if (error && !busy) input.current?.focus();
  }, [error, busy]);

  const link = async (value: string) => {
    setBusy(true);
    setError(null);
    try {
      await elderApi.link(value); // 성공하면 기기 토큰 · 보호자 번호가 저장된다
      onLinked();
    } catch (e) {
      setError(linkError(e));
      setCode('');
    } finally {
      setBusy(false);
    }
  };

  const change = (raw: string) => {
    const digits = raw.replace(/\D/g, '').slice(0, LENGTH);
    setCode(digits);
    if (digits.length === LENGTH && !busy) void link(digits);
  };

  return (
    <main className="screen link" onClick={() => input.current?.focus()}>
      <h1 className="link-title">연결 번호 6자리</h1>
      <p className="link-lead">보호자 앱에 나온 번호예요</p>

      <label className="code-boxes">
        <span className="sr-only">연결 번호</span>
        <input
          ref={input}
          className="code-input"
          value={code}
          onChange={(e) => change(e.target.value)}
          inputMode="numeric"
          pattern="[0-9]*"
          autoComplete="one-time-code"
          maxLength={LENGTH}
          autoFocus
          disabled={busy}
        />
        {Array.from({ length: LENGTH }, (_, i) => (
          <span key={i} className="code-box" data-active={!busy && i === code.length} aria-hidden="true">
            {code[i]}
          </span>
        ))}
      </label>

      <p className="link-message" role={error ? 'alert' : undefined} data-error={Boolean(error)}>
        {busy ? '연결하는 중이에요' : error}
      </p>
    </main>
  );
}
