// 고령자 앱 화면 전환.
// 앱을 열면: 기기 토큰 확인(없으면 연결 번호) → 현재 세션 조회 → 대기 · 안부 전화 → [받기] → 통화 → 종료.
import { useCallback, useEffect, useRef, useState } from 'react';
import { deviceToken, elderApi } from './api/client';
import { SessionStatus } from './api/generated/enums';
import { ApiError, ErrorCode } from './api/http';
import { unlockAudio } from './call/audio';
import { runCall, type Phase } from './call/flow';
import { LinkScreen } from './LinkScreen';
import { Call, Done, ErrorScreen, Idle, Incoming, Loading, type ErrorReason } from './screens';

type Screen =
  | { kind: 'loading' }
  | { kind: 'link' }
  | { kind: 'idle' }
  | { kind: 'incoming'; sessionId: string; scheduledAt: string | null }
  | { kind: 'call'; phase: Phase }
  | { kind: 'done' }
  | { kind: 'error'; reason: ErrorReason };

export function App() {
  const [screen, setScreen] = useState<Screen>({ kind: 'loading' });
  const finishAnswer = useRef<(() => void) | null>(null); // "다 말했어요"를 기다리는 중이면 있다
  const inCall = useRef(false); // [받기] 두 번 눌림 방지

  const checkSession = useCallback(async () => {
    if (!deviceToken.get()) {
      setScreen({ kind: 'link' }); // 처음이거나 연결이 풀렸으면 연결 번호부터
      return;
    }
    setScreen({ kind: 'loading' });
    try {
      const { sessionId, status, scheduledAt } = await elderApi.getCurrentSession();
      const active = status === SessionStatus.WAITING || status === SessionStatus.IN_PROGRESS;
      setScreen(sessionId && active ? { kind: 'incoming', sessionId, scheduledAt } : { kind: 'idle' });
    } catch (e) {
      setScreen({ kind: 'error', reason: toReason(e) });
    }
  }, []);

  useEffect(() => {
    void checkSession();
  }, [checkSession]);

  const accept = (sessionId: string) => {
    if (inCall.current) return;
    inCall.current = true;
    unlockAudio(); // 탭 안에서, 첫 await 전에 오디오를 깨운다

    runCall(sessionId, {
      onPhase: (phase) => setScreen({ kind: 'call', phase }),
      waitForDone: () =>
        new Promise<void>((resolve) => {
          finishAnswer.current = resolve;
        }),
    })
      .then(
        () => setScreen({ kind: 'done' }),
        (e: unknown) => {
          // 이미 끝난 세션이면 완료로 본다
          if (e instanceof ApiError && e.code === ErrorCode.SESSION_ENDED) setScreen({ kind: 'done' });
          else setScreen({ kind: 'error', reason: toReason(e) });
        },
      )
      .finally(() => {
        inCall.current = false;
        finishAnswer.current = null;
      });
  };

  const onDone = () => {
    finishAnswer.current?.();
    finishAnswer.current = null; // 두 번 눌러도 한 번만
  };

  switch (screen.kind) {
    case 'loading':
      return <Loading />;
    case 'link':
      return <LinkScreen onLinked={() => void checkSession()} />;
    case 'idle':
      return <Idle onRefresh={() => void checkSession()} />;
    case 'incoming':
      return <Incoming scheduledAt={screen.scheduledAt} onAccept={() => accept(screen.sessionId)} />;
    case 'call':
      return <Call phase={screen.phase} onDone={onDone} />;
    case 'done':
      return <Done onConfirm={() => void checkSession()} />;
    case 'error':
      return (
        <ErrorScreen
          reason={screen.reason}
          onRetry={() => void checkSession()}
          onRelink={() => setScreen({ kind: 'link' })}
        />
      );
  }
}

/** 오류 → 보여 줄 오류 화면 */
function toReason(e: unknown): ErrorReason {
  if (e instanceof ApiError) {
    if (e.code === ErrorCode.NETWORK) return 'offline';
    if (e.code === ErrorCode.UNAUTHORIZED) {
      deviceToken.clear(); // 연결이 해제됐다 → 새 번호를 받아야 한다
      return 'unlinked';
    }
  }
  if (e instanceof DOMException && (e.name === 'NotAllowedError' || e.name === 'NotFoundError')) {
    return 'mic';
  }
  console.error(e); // 녹음 · 대화 내용은 담기지 않는다
  return 'unknown';
}
