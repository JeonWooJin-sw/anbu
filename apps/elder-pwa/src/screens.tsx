// 고령자 앱 화면들. 문구 · 배치 · 크기는 화면 목업(anbu-screens.html, 어르신 앱 v2) 그대로.
// 화면은 받은 값을 그리기만 하고, 서버 호출은 App.tsx · call/flow.ts가 한다.
import { guardianPhone } from './api/client';
import type { Phase, Progress } from './call/flow';
import { Button, ButtonLink, Icon, type IconName } from '@anbu/ui';
import { useState } from 'react';

export type ErrorReason = 'offline' | 'mic' | 'unlinked' | 'unknown';

export function Loading() {
  return (
    <main className="screen">
      <div className="fill" />
      <p className="label">잠시만요</p>
      <div className="fill" />
    </main>
  );
}

/** E-05 대기. 푸시가 아직 없어서 [다시 확인]으로 새 세션을 찾는다 */
export function Idle({ onRefresh }: { onRefresh: () => void }) {
  return (
    <main className="screen">
      <header className="brand">
        <span className="brand-name">안부</span>
      </header>
      <div className="fill" />
      <p className="title">{'지금은 안부 전화가\n없어요'}</p>
      <div className="fill" />
      <div className="buttons">
        <Button size="lg" icon={<Icon name="arrow-clockwise" size={32} />} onClick={onRefresh}>
          다시 확인
        </Button>
        <CallGuardian variant="secondary" />
      </div>
    </main>
  );
}

interface IncomingProps {
  scheduledAt: string | null;
  /** 이 세션에서 아직 나중에 받기를 안 했으면 true (현재 세션 조회의 canPostpone) */
  canPostpone: boolean;
  busy: boolean;
  onAccept: () => void;
  onPostpone: () => void;
}

/** E-06 안부 전화 · E-06b 나중에 받기. 초록 원이 곧 받기 버튼. 거절 없음 */
export function Incoming({ scheduledAt, canPostpone, busy, onAccept, onPostpone }: IncomingProps) {
  return (
    <main className="screen incoming">
      {scheduledAt && <p className="sub">{formatTime(scheduledAt)}</p>}
      <h1 className="title-xl">안부 전화</h1>
      <div className="fill" />
      <button type="button" className="ring-button" onClick={onAccept} disabled={busy} aria-label="받기">
        <span className="ring ring-outer" />
        <span className="ring ring-inner" />
        <span className="ring-core">
          <Icon name="phone-fill" size={58} />
        </span>
      </button>
      <p className="label">받기</p>
      {canPostpone && (
        <button type="button" className="postpone-button" onClick={onPostpone} disabled={busy}>
          <Icon name="clock" size={22} />
          30분 뒤에 받기
        </button>
      )}
    </main>
  );
}

/** E-06c 미뤘어요. 다시 울릴 시각(remindAt, 한국 시각)을 알려 준다 */
export function Postponed({ remindAt, onConfirm }: { remindAt: string; onConfirm: () => void }) {
  const at = formatRemindAt(remindAt);
  return (
    <main className="screen">
      <div className="fill" />
      <span className="badge muted">
        <Icon name="clock" size={44} />
      </span>
      <h1 className="title gap-top">{at ? `${at}에\n다시 울릴게요` : '조금 뒤에\n다시 울릴게요'}</h1>
      <div className="fill" />
      <div className="buttons">
        <Button size="lg" onClick={onConfirm}>
          확인
        </Button>
      </div>
    </main>
  );
}

const PHASE_LABEL = {
  preparing: '잠시만요',
  playing: '들어 보세요',
  checking: '확인하고 있어요',
} as const;

interface CallProps {
  phase: Phase;
  /** 듣는 중 마이크 입력 크기(0~1) */
  level: number;
  onDone: () => void;
  /** 닫기 확인에서 [그만하기]를 누르면 */
  onClose: () => void;
}

/** E-07a~e 대화 */
export function Call({ phase, level, onDone, onClose }: CallProps) {
  const [confirming, setConfirming] = useState(false);
  const label =
    phase.kind === 'listening'
      ? phase.retry
        ? '한 번 더 말씀해 주세요'
        : '말씀하세요'
      : PHASE_LABEL[phase.kind];

  return (
    <main className="screen call">
      <header className="call-top">
        <span className="voice-pill">
          <Icon name="sparkle-fill" size={18} />
          AI 목소리
        </span>
        <button type="button" className="close-button" onClick={() => setConfirming(true)} aria-label="그만하기">
          <Icon name="x" size={22} />
        </button>
      </header>

      <section className="question">
        {phase.progress && <Dots progress={phase.progress} />}
        {phase.kind === 'preparing' ? (
          <>
            <span className="skeleton" />
            <span className="skeleton short" />
          </>
        ) : (
          <p className="caption" data-dim={phase.kind === 'checking'}>
            {phase.text}
          </p>
        )}
      </section>

      <div className="fill" />
      <Visual kind={phase.kind} />
      <p className="label" aria-live="polite">
        {label}
      </p>
      <div className="fill" />

      <div className="call-bottom">
        {phase.kind === 'listening' && (
          <>
            <Bars level={level} />
            <Button size="lg" icon={<Icon name="check" size={32} />} onClick={onDone}>
              다 말했어요
            </Button>
          </>
        )}
      </div>

      {confirming && (
        <div className="confirm" role="dialog" aria-modal="true" aria-labelledby="confirm-title">
          <div className="confirm-box">
            <p id="confirm-title" className="title">
              안부를 그만할까요?
            </p>
            <p className="sub">답하신 데까지 보호자에게 전해요</p>
            <div className="buttons">
              <Button size="lg" onClick={() => setConfirming(false)}>
                계속하기
              </Button>
              <Button
                size="lg"
                variant="secondary"
                onClick={() => {
                  setConfirming(false);
                  onClose();
                }}
              >
                그만하기
              </Button>
            </div>
          </div>
        </div>
      )}
    </main>
  );
}

/** 진행 점: 지난 질문은 채운 초록, 지금 질문은 초록 테두리, 남은 질문은 회색 */
function Dots({ progress }: { progress: Progress }) {
  return (
    <div className="dots" aria-label={`${progress.total}개 중 ${progress.no}번째 질문`}>
      {Array.from({ length: progress.total }, (_, i) => (
        <span
          key={i}
          className="dot"
          data-state={i + 1 < progress.no ? 'done' : i + 1 === progress.no ? 'now' : 'next'}
        />
      ))}
    </div>
  );
}

/** 가운데 원 — 단계마다 모양이 다르다 */
function Visual({ kind }: { kind: Phase['kind'] }) {
  return (
    <div className={`visual visual-${kind}`} aria-hidden="true">
      {kind === 'preparing' && (
        <span className="visual-core">
          <span className="typing" />
          <span className="typing" />
          <span className="typing" />
        </span>
      )}
      {kind === 'playing' && (
        <>
          <span className="ring ring-outer" />
          <span className="ring ring-inner" />
          <span className="visual-core">
            <Icon name="speaker-high-fill" size={52} />
          </span>
        </>
      )}
      {kind === 'listening' && (
        <>
          <span className="ring ring-outer" />
          <span className="visual-core">
            <Icon name="microphone-fill" size={56} />
          </span>
        </>
      )}
      {kind === 'checking' && (
        <>
          <span className="spinner" />
          <span className="visual-core">
            <Icon name="waveform" size={52} />
          </span>
        </>
      )}
    </div>
  );
}

/** 듣는 중 소리 막대 (03 §9.2 ⑦). 목업 높이 모양을 입력 크기만큼 키운다 */
const BAR_HEIGHTS = [10, 22, 38, 26, 48, 34, 18, 40, 28, 14, 24, 12];
/** 이 크기(RMS)면 막대가 목업 높이까지 다 찬다 */
const FULL_LEVEL = 0.15;
const MIN_BAR = 6;
function Bars({ level }: { level: number }) {
  const scale = Math.min(1, level / FULL_LEVEL);
  return (
    <div className="bars" aria-hidden="true">
      {BAR_HEIGHTS.map((h, i) => (
        <span key={i} className="bar" style={{ height: Math.max(MIN_BAR, h * scale) }} />
      ))}
    </div>
  );
}

/** E-11 대화 종료. 저절로 닫히지 않게 확인 버튼 */
export function Done({ onConfirm }: { onConfirm: () => void }) {
  return (
    <main className="screen">
      <div className="fill" />
      <span className="badge">
        <Icon name="check" size={56} />
      </span>
      <h1 className="title-xl gap-top">오늘 안부 끝</h1>
      <p className="thanks">고맙습니다</p>
      <div className="fill" />
      <div className="buttons">
        <Button size="lg" onClick={onConfirm}>
          확인
        </Button>
      </div>
    </main>
  );
}

/**
 * E-09 보호자에게 알렸어요. 위험 발언으로 통화가 끝나면 서버가 보호자에게 바로 알린다(03 §5.3 · R-01).
 * 109 안내(E-09b)는 명세에 없어 넣지 않는다.
 */
export function Alerted({ onConfirm }: { onConfirm: () => void }) {
  const hasPhone = Boolean(guardianPhone.get());
  return (
    <main className="screen">
      <div className="fill" />
      <span className="badge muted alert">
        <Icon name="bell-fill" size={44} />
      </span>
      <h1 className="title gap-top">{'보호자에게 바로\n알렸어요'}</h1>
      {hasPhone && <p className="sub">{'초록 버튼을 누르면\n바로 전화돼요'}</p>}
      <div className="fill" />
      <div className="buttons">
        <CallGuardian variant="primary" />
        <Button size="lg" variant={hasPhone ? 'secondary' : 'primary'} onClick={onConfirm}>
          확인
        </Button>
      </div>
    </main>
  );
}

const ERROR_COPY: Record<ErrorReason, { icon: IconName; title: string; sub?: string; retry?: string }> = {
  offline: { icon: 'wifi-slash', title: '인터넷이\n끊겼어요', retry: '다시 시도' }, // E-12a
  mic: { icon: 'microphone-slash', title: '마이크가\n꺼져 있어요', sub: '설정에서 켜 주세요', retry: '다시 확인' }, // E-12b
  unlinked: { icon: 'link-break', title: '연결이\n끊겼어요', sub: '보호자에게 새 번호를 받아요' }, // E-12c
  unknown: { icon: 'arrow-clockwise', title: '잠시 문제가\n생겼어요', retry: '다시 시도' },
};

interface ErrorScreenProps {
  reason: ErrorReason;
  onRetry: () => void;
  /** E-12c [번호 다시 넣기] → 연결 번호 화면 */
  onRelink: () => void;
}

/** E-12a~c 오류 */
export function ErrorScreen({ reason, onRetry, onRelink }: ErrorScreenProps) {
  const copy = ERROR_COPY[reason];
  return (
    <main className="screen">
      <div className="fill" />
      <span className="badge muted">
        <Icon name={copy.icon} size={44} />
      </span>
      <h1 className="title gap-top">{copy.title}</h1>
      {copy.sub && <p className="sub">{copy.sub}</p>}
      <div className="fill" />
      <div className="buttons">
        {copy.retry ? (
          <>
            <Button size="lg" icon={<Icon name="arrow-clockwise" size={32} />} onClick={onRetry}>
              {copy.retry}
            </Button>
            <CallGuardian variant="secondary" />
          </>
        ) : (
          <>
            <CallGuardian variant="primary" />
            <Button size="lg" variant="secondary" onClick={onRelink}>
              번호 다시 넣기
            </Button>
          </>
        )}
      </div>
    </main>
  );
}

/** [보호자에게 전화] — 기기 연결 때 받은 번호. 없으면 숨긴다 */
function CallGuardian({ variant }: { variant: 'primary' | 'secondary' }) {
  const phone = guardianPhone.get();
  if (!phone) return null;
  return (
    <ButtonLink size="lg" variant={variant} href={`tel:${phone}`} icon={<Icon name="phone-fill" size={32} />}>
      보호자에게 전화
    </ButtonLink>
  );
}

const timeFormat = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul',
  hour: 'numeric',
  minute: '2-digit',
});

/** UTC 시각 → 한국 시각 "오전 9:00" (API는 UTC, 화면은 Asia/Seoul) */
function formatTime(iso: string): string {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? '' : timeFormat.format(date);
}

const clock24 = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Seoul',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

/** UTC 시각 → 어르신께 말하듯 "9시 30분" · "10시" (목업 E-06c). 읽을 수 없으면 '' */
function formatRemindAt(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';
  const [h = 0, m = 0] = clock24.format(date).split(':').map(Number);
  const hour = h % 12 === 0 ? 12 : h % 12;
  return m === 0 ? `${hour}시` : `${hour}시 ${m}분`;
}
