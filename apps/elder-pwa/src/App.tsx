// 고령자 앱 화면 전환.
// 앱을 열면: 기기 토큰 확인(없으면 설치 안내 → 연결 번호 → 권한) → 현재 세션 조회 → 대기 · 안부 전화 → [받기] → 통화 → 종료.
// 안부 전화에서 [30분 뒤에 받기] → 미뤘어요. 통화 중 [닫기] → 부분 완료로 종료. 위험 발언 → 보호자에게 알렸어요.
import { useCallback, useEffect, useRef, useState } from 'react';
import { deviceToken, elderApi } from './api/client';
import { SessionStatus } from './api/generated/enums';
import { ApiError, ErrorCode } from './api/http';
import { unlockAudio } from './call/audio';
import { runCall, type Phase } from './call/flow';
import { InstallScreen, isInstalledApp } from './InstallScreen';
import { LinkScreen } from './LinkScreen';
import { PermissionScreen } from './PermissionScreen';
import { permissionsDone, refreshSubscription } from './push';
import { Alerted, Call, Done, ErrorScreen, Idle, Incoming, Loading, Postponed, type ErrorReason } from './screens';

type Screen =
  | { kind: 'loading' }
  | { kind: 'install' }
  | { kind: 'link' }
  | { kind: 'permissions' }
  | { kind: 'idle' }
  | { kind: 'incoming'; sessionId: string; scheduledAt: string | null; canPostpone: boolean }
  | { kind: 'postponed'; remindAt: string }
  | { kind: 'call'; phase: Phase }
  | { kind: 'done' }
  | { kind: 'alerted' }
  | { kind: 'error'; reason: ErrorReason };

export function App() {
  const [screen, setScreen] = useState<Screen>({ kind: 'loading' });
  const [level, setLevel] = useState(0); // 듣는 중 마이크 입력 크기
  const [busy, setBusy] = useState(false); // 나중에 받기 요청 중
  const finishAnswer = useRef<(() => void) | null>(null); // "다 말했어요"를 기다리는 중이면 있다
  const closeCall = useRef<AbortController | null>(null); // 통화 중이면 있다. abort = 닫기

  /** quiet면 확인하는 동안 지금 화면을 그대로 둔다 (대기 화면 자동 확인) */
  const checkSession = useCallback(async (quiet = false) => {
    if (!deviceToken.get()) {
      // 처음이거나 연결이 풀렸으면 연결 번호부터. 브라우저 탭으로 열었으면 홈 화면 추가 안내를 먼저 보여 준다(E-00)
      setScreen({ kind: isInstalledApp() ? 'link' : 'install' });
      return;
    }
    if (!permissionsDone.get()) {
      setScreen({ kind: 'permissions' }); // 연결은 했지만 권한 화면을 끝내지 않았다
      return;
    }
    if (!quiet) setScreen({ kind: 'loading' });
    try {
      const { sessionId, status, scheduledAt, canPostpone } = await elderApi.getCurrentSession();
      const active = status === SessionStatus.WAITING || status === SessionStatus.IN_PROGRESS;
      setScreen(sessionId && active ? { kind: 'incoming', sessionId, scheduledAt, canPostpone } : { kind: 'idle' });
    } catch (e) {
      setScreen({ kind: 'error', reason: toReason(e) });
    }
  }, []);

  useEffect(() => {
    void checkSession();
    if (deviceToken.get()) refreshSubscription(); // 이미 알림을 허용한 기기면 구독을 다시 등록해 둔다
  }, [checkSession]);

  // 통화 중에 새로고침 · 뒤로가기로 나가려 하면 브라우저가 "나가시겠어요?"를 묻게 한다.
  // 폰 브라우저는 이 경고를 안 띄우기도 해서 완전히 막지는 못한다. 당겨서 새로고침은 elder.css에서 막는다.
  const inCall = screen.kind === 'call';
  useEffect(() => {
    if (!inCall) return;
    const warn = (e: BeforeUnloadEvent) => e.preventDefault();
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [inCall]);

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
    if (closeCall.current) return; // [받기] 두 번 눌림 방지
    const controller = new AbortController();
    closeCall.current = controller;
    unlockAudio(); // 탭 안에서, 첫 await 전에 오디오를 깨운다

    runCall(sessionId, {
      onPhase: (phase) => {
        setLevel(0);
        setScreen({ kind: 'call', phase });
      },
      onLevel: setLevel,
      waitForDone: () =>
        new Promise<void>((resolve) => {
          finishAnswer.current = resolve;
        }),
      signal: controller.signal,
    })
      .then(
        (outcome) => setScreen({ kind: outcome === 'danger' ? 'alerted' : 'done' }),
        (e: unknown) => {
          // 이미 끝난 세션이면 완료로 본다
          if (e instanceof ApiError && e.code === ErrorCode.SESSION_ENDED) setScreen({ kind: 'done' });
          else setScreen({ kind: 'error', reason: toReason(e) });
        },
      )
      .finally(() => {
        closeCall.current = null;
        finishAnswer.current = null;
      });
  };

  const onDone = () => {
    finishAnswer.current?.();
    finishAnswer.current = null; // 두 번 눌러도 한 번만
  };

  const postpone = async (sessionId: string) => {
    setBusy(true);
    try {
      const { remindAt } = await elderApi.postpone(sessionId);
      setScreen({ kind: 'postponed', remindAt });
    } catch (e) {
      const firstRemindAt = e instanceof ApiError ? e.details.remindAt : undefined;
      if (e instanceof ApiError && e.code === ErrorCode.ALREADY_POSTPONED && typeof firstRemindAt === 'string') {
        setScreen({ kind: 'postponed', remindAt: firstRemindAt }); // 이미 미뤘으면 처음 정한 시각을 다시 알려 준다
      } else if (e instanceof ApiError && e.code === ErrorCode.SESSION_ENDED) {
        void checkSession();
      } else {
        setScreen({ kind: 'error', reason: toReason(e) });
      }
    } finally {
      setBusy(false);
    }
  };

  switch (screen.kind) {
    case 'loading':
      return <Loading />;
    case 'install':
      return <InstallScreen onNext={() => setScreen({ kind: 'link' })} />;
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
      return (
        <Incoming
          scheduledAt={screen.scheduledAt}
          canPostpone={screen.canPostpone}
          busy={busy}
          onAccept={() => accept(screen.sessionId)}
          onPostpone={() => void postpone(screen.sessionId)}
        />
      );
    case 'postponed':
      // 미룬 뒤에는 대기 화면으로. 다시 울릴 때 알림이 온다
      return <Postponed remindAt={screen.remindAt} onConfirm={() => setScreen({ kind: 'idle' })} />;
    case 'call':
      return <Call phase={screen.phase} level={level} onDone={onDone} onClose={() => closeCall.current?.abort()} />;
    case 'done':
      return <Done onConfirm={() => void checkSession()} />;
    case 'alerted':
      return <Alerted onConfirm={() => void checkSession()} />;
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
