// G-09 홈 — 오늘 안부 상태(02 §6.1: 예정 · 진행 중 · 완료 · 부분 완료 · 미응답)와 오늘 판정.
// 상태는 고령자 목록(GET /elders), 한 줄 요약 · 질문별 판정은 그날 결과(GET /checks?date=)에서 읽는다.
// 하루짜리 주의는 알림 없이 화면에만 보이므로(01 FR-15) 오늘 판정을 홈에 표시한다. 문구 · 색은 안부 상세와 같다(03 §9.5 ⑥).
// 이번 범위 밖: 이번 주 줄(기간별 이력 API 미구현), 진행 중 "N개 중 M개", 미응답 [전화하기], 아래 탭.
import { Button, Icon } from '@anbu/ui';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type CheckResult, type ElderList } from '../api/client';
import { SessionStatus } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { answerVerdict, bySeverity, CATEGORY_LABEL, RESULT_LABEL } from '../results';
import { currentElderId } from '../setup/draft';
import { formatCallTime } from '../setup/Step4CallTime';
import { formatClock, formatDuration, minutesUntil, seoulToday } from '../time';

type Elder = ElderList['elders'][number];

/** 진행 중일 때 다시 불러오는 간격 (목업 G-09e: 5초) */
const POLL_MS = 5000;
/** 끝난 뒤 한 줄 요약을 기다리는 최대 시간 */
const SUMMARY_WAIT_MS = 60_000;
/** 완료 카드에 미리 보여 줄 질문 수 (살펴볼 것부터) */
const PREVIEW = 3;

const isDone = (s: SessionStatus) => s === SessionStatus.COMPLETED || s === SessionStatus.PARTIAL;
/** 어제 한국 날짜 'YYYY-MM-DD' (한국은 서머타임이 없어 24시간을 빼면 된다) */
const seoulYesterday = () => seoulToday(new Date(Date.now() - 24 * 60 * 60 * 1000));

export function HomePage() {
  const navigate = useNavigate();
  const [elder, setElder] = useState<Elder | null | undefined>(undefined); // undefined = 불러오는 중, null = 없음
  const [today, setToday] = useState<CheckResult | null>(null); // 완료 · 부분 완료일 때만
  const [yesterday, setYesterday] = useState<CheckResult | null>(null); // 안부 전일 때만
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const fail = useCallback(
    (e: unknown) => (isUnauthorized(e) ? navigate('/login', { replace: true }) : setError(errorMessage(e))),
    [navigate],
  );

  const load = useCallback(async () => {
    let found: Elder | null;
    try {
      const { elders } = await guardianApi.listElders();
      found = elders.find((x) => x.elderId === currentElderId.get()) ?? elders[0] ?? null;
      if (found) currentElderId.set(found.elderId);
      setElder(found);
    } catch (e) {
      fail(e);
      return;
    }
    if (!found?.linked) return;

    // 결과는 덧붙이는 정보라, 실패해도 홈은 목록만으로 그대로 보인다
    const { elderId, todayStatus } = found;
    const [t, y] = await Promise.all([
      isDone(todayStatus) ? guardianApi.getCheckResult(elderId, seoulToday()).catch(() => null) : null,
      todayStatus === SessionStatus.WAITING
        ? guardianApi.getCheckResult(elderId, seoulYesterday()).catch(() => null)
        : null,
    ]);
    setToday(t);
    setYesterday(y);
  }, [fail]);

  useEffect(() => {
    void load();
  }, [load]);

  // 진행 중이면 끝날 때까지 다시 불러온다. 요약은 통화가 끝난 뒤 따로 만들어지므로(03 §8.1 summarize, 비동기)
  // 끝났는데 한 줄 요약이 아직 없으면 조금 더(최대 SUMMARY_WAIT_MS) 불러온다.
  const inProgress = elder?.todayStatus === SessionStatus.IN_PROGRESS;
  const waitingSummary = !!elder && isDone(elder.todayStatus) && today !== null && !today.oneLine;
  const summaryWaitStart = useRef<number | null>(null);
  useEffect(() => {
    if (!waitingSummary) summaryWaitStart.current = null;
    else summaryWaitStart.current ??= Date.now();
    const keepWaiting = waitingSummary && Date.now() - (summaryWaitStart.current ?? 0) < SUMMARY_WAIT_MS;
    if (!inProgress && !keepWaiting) return;
    const id = window.setInterval(() => void load(), POLL_MS);
    return () => window.clearInterval(id);
  }, [inProgress, waitingSummary, today, load]);

  const ringNow = async () => {
    if (!elder) return;
    setBusy(true);
    setError(null);
    try {
      await guardianApi.ringNow(elder.elderId);
      setNotice(`${elder.name} 폰으로 안부 전화를 보냈어요. 받으시면 시작돼요`);
      await load();
    } catch (e) {
      fail(e);
    } finally {
      setBusy(false);
    }
  };

  const logout = () => {
    guardianApi.logout();
    currentElderId.clear();
    navigate('/login', { replace: true });
  };

  if (elder === null) return <Navigate to="/setup/1" replace />;

  const status = elder?.todayStatus;
  const showYesterday = status === SessionStatus.WAITING && yesterday && yesterday.status !== SessionStatus.WAITING;
  const showNext = elder?.linked && elder.callTime && status && (isDone(status) || status === SessionStatus.NO_ANSWER);

  return (
    <main className="page home">
      <header className="home-header">
        <h1>{elder?.name ?? ''}</h1>
        <button type="button" className="text-button" onClick={logout}>
          로그아웃
        </button>
      </header>
      <div className="home-body">
        {elder && (
          <TodayCard
            elder={elder}
            today={today}
            busy={busy}
            onRingNow={ringNow}
            onLink={() => navigate('/link')}
            onDetail={() => navigate('/result/today')}
          />
        )}
        {notice && <p className="home-notice">{notice}</p>}
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        {showYesterday && <YesterdayCard result={yesterday} onOpen={() => navigate(`/result/${yesterday.date}`)} />}
        {showNext && elder.callTime && (
          <section className="card next-card">
            <div className="next-text">
              <p className="card-meta">다음 안부</p>
              <p className="card-title">내일 {formatCallTime(elder.callTime)}</p>
            </div>
            {status !== SessionStatus.NO_ANSWER && (
              <Button variant="secondary" block={false} disabled={busy} onClick={ringNow}>
                지금 보내기
              </Button>
            )}
          </section>
        )}
      </div>
    </main>
  );
}

interface TodayCardProps {
  elder: Elder;
  today: CheckResult | null;
  busy: boolean;
  onRingNow: () => void;
  onLink: () => void;
  onDetail: () => void;
}

/** 오늘 상태 카드 — 연결 전 / 예정 / 진행 중 / 완료 · 부분 완료 / 미응답 */
function TodayCard({ elder, today, busy, onRingNow, onLink, onDetail }: TodayCardProps) {
  if (!elder.linked) {
    return (
      <section className="card">
        <h2 className="card-title">{elder.name} 폰을 연결해 주세요</h2>
        <p className="card-sub">연결해야 안부를 여쭐 수 있어요</p>
        <Button onClick={onLink}>폰 연결하기</Button>
      </section>
    );
  }

  switch (elder.todayStatus) {
    case SessionStatus.COMPLETED:
    case SessionStatus.PARTIAL:
      return <DoneCard elder={elder} today={today} onDetail={onDetail} />;

    case SessionStatus.IN_PROGRESS:
      return (
        <section className="card">
          <p className="card-meta" data-tone="normal">
            <span className="status-dot" />
            진행 중
          </p>
          <h2 className="card-title">지금 대답하고 계세요</h2>
          <p className="card-sub">끝나면 바로 정리해 드려요</p>
        </section>
      );

    case SessionStatus.NO_ANSWER:
      return (
        <section className="card">
          <p className="card-meta" data-tone="danger">
            <Icon name="warning-circle-fill" size={18} />
            미응답 · 확인 필요
          </p>
          <h2 className="card-title">
            {elder.callTime ? `${formatCallTime(elder.callTime)} 안부를 안 받으셨어요` : '안부 전화를 안 받으셨어요'}
          </h2>
          <Button variant="secondary" disabled={busy} onClick={onRingNow}>
            다시 보내기
          </Button>
        </section>
      );

    default: {
      // WAITING — 정시 전이거나, 보냈는데 아직 받지 않으심
      const left = elder.callTime ? minutesUntil(elder.callTime) : null;
      return (
        <section className="card">
          <p className="card-meta">
            <Icon name="clock" size={16} />
            예정{elder.callTime && ` · 오늘 ${formatCallTime(elder.callTime)}`}
          </p>
          <h2 className="card-title">{left !== null ? `${formatDuration(left)} 뒤에 여쭤봐요` : '받으시길 기다리고 있어요'}</h2>
          <Button variant="secondary" disabled={busy} onClick={onRingNow}>
            지금 보내기
          </Button>
        </section>
      );
    }
  }
}

/** 완료 · 부분 완료 (G-09 · G-09f): 시각 · 길이, 오늘 판정, 한 줄 요약, 살펴볼 질문 3개 */
function DoneCard({ elder, today, onDetail }: { elder: Elder; today: CheckResult | null; onDetail: () => void }) {
  const partial = elder.todayStatus === SessionStatus.PARTIAL;
  const verdict = elder.todayResult ? RESULT_LABEL[elder.todayResult] : null;
  const answers = today?.answers ?? [];
  const title = today?.oneLine ?? elder.todayOneLine ?? (partial ? '중간에 끝났어요' : '오늘 안부를 마쳤어요');

  return (
    <section className="card">
      <p className="card-meta" data-tone={partial ? undefined : 'normal'}>
        <Icon name={partial ? 'clock' : 'check-circle-fill'} size={16} />
        {partial ? '부분 완료' : '완료'}
        {today?.startedAt && ` · ${formatClock(today.startedAt)}`}
        {today?.durationSec != null && ` · ${formatDuration(Math.max(1, Math.round(today.durationSec / 60)))}`}
      </p>
      <h2 className="card-title">{title}</h2>
      {verdict && (
        <span className="verdict" data-tone={verdict.tone}>
          {verdict.tone === 'danger' && <Icon name="warning-circle-fill" size={16} />}
          {verdict.label}
        </span>
      )}

      {answers.length > 0 ? (
        <>
          <ul className="home-answers">
            {bySeverity(answers)
              .slice(0, PREVIEW)
              .map((a, i) => {
                const c = CATEGORY_LABEL[a.category];
                const r = answerVerdict(a);
                return (
                  <li key={i}>
                    <span className="answer-icon">
                      <Icon name={c.icon} size={18} />
                    </span>
                    <span className="home-answer-category">{c.label}</span>
                    <span className="verdict" data-tone={r.tone}>
                      {r.tone === 'danger' && <Icon name="warning-circle-fill" size={14} />}
                      {r.label}
                    </span>
                  </li>
                );
              })}
          </ul>
          <button type="button" className="more-button" onClick={onDetail}>
            {answers.length}개 모두 보기
            <Icon name="caret-right" size={16} />
          </button>
        </>
      ) : (
        <Button variant="secondary" icon={<Icon name="caret-right" size={20} />} onClick={onDetail}>
          자세히 보기
        </Button>
      )}
    </section>
  );
}

/** 안부 전에 보여 주는 어제 안부 (G-09b). 누르면 어제 상세 */
function YesterdayCard({ result, onOpen }: { result: CheckResult; onOpen: () => void }) {
  const verdict = result.result ? RESULT_LABEL[result.result] : null;
  const title =
    result.oneLine ??
    (result.status === SessionStatus.NO_ANSWER ? '어제 안부를 안 받으셨어요' : '어제 안부를 마쳤어요');

  return (
    <button type="button" className="card yesterday-card" onClick={onOpen}>
      <span className="yesterday-text">
        <span className="card-meta">어제{result.startedAt && ` ${formatClock(result.startedAt)}`}</span>
        <span className="card-title">{title}</span>
        {verdict && (
          <span className="verdict" data-tone={verdict.tone}>
            {verdict.tone === 'danger' && <Icon name="warning-circle-fill" size={14} />}
            {verdict.label}
          </span>
        )}
      </span>
      <Icon name="caret-right" size={20} />
    </button>
  );
}
