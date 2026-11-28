// 고령자 앱 화면 전환.
// 앱을 열면: 기기 토큰 확인(없으면 연결 번호 → 권한) → 현재 세션 조회 → 대기 · 안부 전화 → [받기] → 통화 → 종료.
// 대기 화면에서는 앱으로 돌아오거나 안부 전화 알림이 오면 저절로 다시 확인한다(E-05, [다시 확인] 없음).
import { useCallback, useEffect, useRef, useState } from 'react';
import { deviceToken, elderApi } from './api/client';
import { SessionStatus } from './api/generated/enums';
import { ApiError, ErrorCode } from './api/http';
import { unlockAudio } from './call/audio';
import { runCall, type Phase } from './call/flow';
import { LinkScreen } from './LinkScreen';
import { PermissionScreen } from './PermissionScreen';
import { permissionsDone, refreshSubscription } from './push';
import { Call, Done, ErrorScreen, Idle, Incoming, Loading, type ErrorReason } from './screens';

type Screen =
  | { kind: 'loading' }
  | { kind: 'link' }
  | { kind: 'permissions' }
  | { kind: 'idle' }
  | { kind: 'incoming'; sessionId: string; scheduledAt: string | null }
  | { kind: 'call'; phase: Phase }
  | { kind: 'done' }
  | { kind: 'error'; reason: ErrorReason };

export function App() {
  const [screen, setScreen] = useState<Screen>({ kind: 'loading' });
  const finishAnswer = useRef<(() => void) | null>(null); // "다 말했어요"를 기다리는 중이면 있다
  const inCall = useRef(false); // [받기] 두 번 눌림 방지

  /** quiet면 확인하는 동안 지금 화면을 그대로 둔다 (대기 화면 자동 확인) */
  const checkSession = useCallback(async (quiet = false) => {
    if (!deviceToken.get()) {
      setScreen({ kind: 'link' }); // 처음이거나 연결이 풀렸으면 연결 번호부터
      return;
    }
    if (!permissionsDone.get()) {
      setScreen({ kind: 'permissions' }); // 연결은 했지만 권한 화면을 끝내지 않았다
      return;
    }
    if (!quiet) setScreen({ kind: 'loading' });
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
    if (deviceToken.get()) refreshSubscription(); // 이미 알림을 허용한 기기면 구독을 다시 등록해 둔다
  }, [checkSession]);

  // 대기 화면일 때만: 앱으로 돌아오거나(화면 켜짐 · 앱 전환) 알림이 오면(sw.js) 새 안부가 있는지 본다
  const idle = screen.kind === 'idle';
  useEffect(() => {
    if (!idle) return;
    const recheck = () => document.visibilityState === 'visible' && void checkSession(true);
    const onMessage = (e: MessageEvent<{ type?: string }>) => e.data?.type === 'check-session' && recheck();
    document.addEventListener('visibilitychange', recheck);
    navigator.serviceWorker?.addEventListener('message', onMessage);
    return () => {
      document.removeEventListener('visibilitychange', recheck);
      navigator.serviceWorker?.removeEventListener('message', onMessage);
    };
  }, [idle, checkSession]);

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
      return (
        <LinkScreen
          onLinked={() => {
            permissionsDone.clear(); // 새로 연결한 기기는 권한 화면부터
            setScreen({ kind: 'permissions' });
          }}
        />
      );
    case 'permissions':
      return (
        <PermissionScreen
          onDone={() => {
            permissionsDone.set('true');
            void checkSession();
          }}
        />
      );
    case 'idle':
      return <Idle />;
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
