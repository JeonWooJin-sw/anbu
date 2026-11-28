// G-09 홈 — 오늘 안부 상태(02 §6.1: 예정 · 진행 중 · 완료 · 부분 완료 · 미응답)와 오늘 판정.
// 상태는 고령자 목록(GET /elders), 한 줄 요약 · 질문별 판정은 그날 결과(GET /checks?date=)에서 읽는다.
// 하루짜리 주의는 알림 없이 화면에만 보이므로(01 FR-15) 오늘 판정을 홈에 표시한다. 문구 · 색은 안부 상세와 같다(03 §9.5 ⑥).
// 진행 점 · "N개 중 M개"의 전체 수는 설정의 totalQuestions, 답한 수는 오늘 결과의 대답 수다.
// 이번 주 줄은 기간별 이력(GET .../checks/history)으로 그린다(WeekCard). 이번 범위 밖: 미응답 [전화하기].
// 알림을 아직 안 물었으면 [켜기] 카드를 보여 준다. 위험 · 미응답 · 주의는 알림으로 알려야 해서(01 FR-14 · FR-15, #103).
// 이번 범위 밖: 이번 주 줄(기간별 이력 API 미구현), 미응답 [전화하기].
import { Button, Icon } from '@anbu/ui';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type CheckHistory, type CheckResult, type ElderList } from '../api/client';
import { QuestionResult, SessionStatus } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { TabBar } from '../components/TabBar';
import { WeekCard } from '../components/WeekCard';
import { notificationState, refreshSubscription, requestNotifications } from '../push';
import { answerVerdict, bySeverity, CATEGORY_LABEL, RESULT_LABEL } from '../results';
import { currentElderId } from '../setup/draft';
import { formatCallTime } from '../setup/Step4CallTime';
import { formatClock, formatDuration, minutesUntil, seoulToday, weekDates } from '../time';

type Elder = ElderList['elders'][number];

/** 진행 중일 때 다시 불러오는 간격 (목업 G-09e: 5초) */
const POLL_MS = 5000;
/** 끝난 뒤 한 줄 요약을 기다리는 최대 시간 */
const SUMMARY_WAIT_MS = 60_000;
/** 완료 카드에 미리 보여 줄 질문 수 (살펴볼 것부터) */
const PREVIEW = 3;

const isDone = (s: SessionStatus) => s === SessionStatus.COMPLETED || s === SessionStatus.PARTIAL;
type Answer = CheckResult['answers'][number];
/** 묻지 못했거나 알아듣지 못한 질문(전사 없는 미확인)은 한 줄로 묶는다 (목업 G-09f) */
const isUnheard = (a: Answer) => a.result === QuestionResult.UNCONFIRMED && !a.answer.trim();
/** "8개 중 3개". 전체 수를 모르면 '' */
const ofTotal = (answered: number, total: number | null) => (total ? `${total}개 중 ${answered}개` : '');
/** 어제 한국 날짜 'YYYY-MM-DD' (한국은 서머타임이 없어 24시간을 빼면 된다) */
const seoulYesterday = () => seoulToday(new Date(Date.now() - 24 * 60 * 60 * 1000));

export function HomePage() {
  const navigate = useNavigate();
  const [elder, setElder] = useState<Elder | null | undefined>(undefined); // undefined = 불러오는 중, null = 없음
  const [today, setToday] = useState<CheckResult | null>(null); // 진행 중 · 완료 · 부분 완료일 때만
  const [total, setTotal] = useState<number | null>(null); // 설정의 질문 수
  const [yesterday, setYesterday] = useState<CheckResult | null>(null); // 안부 전일 때만
  const [week, setWeek] = useState<CheckHistory['items']>([]); // 이번 주 월~일 이력
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [askAlerts, setAskAlerts] = useState(() => notificationState() === 'prompt');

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
    const started = isDone(todayStatus) || todayStatus === SessionStatus.IN_PROGRESS;
    const thisWeek = weekDates(seoulToday());
    const [t, y, s, w] = await Promise.all([
      started ? guardianApi.getCheckResult(elderId, seoulToday()).catch(() => null) : null,
      todayStatus === SessionStatus.WAITING || todayStatus === SessionStatus.IN_PROGRESS
        ? guardianApi.getCheckResult(elderId, seoulYesterday()).catch(() => null)
        : null,
      guardianApi.getSettings(elderId).catch(() => null),
      guardianApi.getCheckHistory(elderId, thisWeek[0] ?? '', thisWeek[6] ?? '').catch(() => null),
    ]);
    setToday(t);
    setYesterday(y);
    if (w) setWeek(w.items);
    if (s) setTotal(s.totalQuestions);
  }, [fail]);

  useEffect(() => {
    void load();
    refreshSubscription(); // 이미 알림을 허용한 기기면 이 계정으로 구독을 다시 등록해 둔다
  }, [load]);

  const turnOnAlerts = () => void requestNotifications().then((s) => setAskAlerts(s === 'prompt'));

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

  if (elder === null) return <Navigate to="/setup/1" replace />;

  const status = elder?.todayStatus;
  const showYesterday =
    (status === SessionStatus.WAITING || status === SessionStatus.IN_PROGRESS) &&
    yesterday &&
    yesterday.status !== SessionStatus.WAITING;
  const showNext = elder?.linked && elder.callTime && status && (isDone(status) || status === SessionStatus.NO_ANSWER);

  return (
    <main className="page home">
      <header className="home-header">
        <h1>{elder?.name ?? ''}</h1>
      </header>
      <div className="home-body">
        {elder && (
          <TodayCard
            elder={elder}
            today={today}
            total={total}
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
        {elder && <WeekCard today={seoulToday()} items={week} onOpen={(date) => navigate(`/result/${date}`)} />}
        {elder && !elder.linked && elder.callTime && (
          <section className="card next-card">
            <div className="next-text">
              <p className="card-meta">첫 안부</p>
              <p className="card-title">연결하면 {formatCallTime(elder.callTime)}</p>
            </div>
          </section>
        )}
        {askAlerts && (
          <section className="card next-card">
            <div className="next-text">
              <p className="card-title">알림을 켜 주세요</p>
              <p className="card-sub">위험한 말씀이나 안부를 안 받으시면 바로 알려 드려요</p>
            </div>
            <Button variant="secondary" block={false} onClick={turnOnAlerts}>
              켜기
            </Button>
          </section>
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
      <TabBar />
    </main>
  );
}

interface TodayCardProps {
  elder: Elder;
  today: CheckResult | null;
  total: number | null;
  busy: boolean;
  onRingNow: () => void;
  onLink: () => void;
  onDetail: () => void;
}

/** 오늘 상태 카드 — 연결 전 / 예정 / 진행 중 / 완료 · 부분 완료 / 미응답 */
function TodayCard({ elder, today: loaded, total, busy, onRingNow, onLink, onDetail }: TodayCardProps) {
  // 목록과 오늘 결과는 따로 불러온다. 통화가 막 끝나 목록만 먼저 완료로 바뀐 사이에는
  // 진행 중에 받아 둔 결과(판정 null)를 완료 카드에 쓰지 않는다 (#121)
  const today = loaded?.status === elder.todayStatus ? loaded : null;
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
      return <DoneCard elder={elder} today={today} total={total} onDetail={onDetail} />;

    case SessionStatus.IN_PROGRESS: {
      // G-09e: 진행 점이 5초마다 찬다 (위 다시 불러오기)
      const answered = today?.answers.length ?? 0;
      return (
        <section className="card">
          <p className="card-meta" data-tone="normal">
            <span className="status-dot" />
            진행 중{total ? ` · ${ofTotal(answered, total)}` : ''}
          </p>
          <h2 className="card-title">지금 대답하고 계세요</h2>
          <p className="card-sub">끝나면 바로 정리해 드려요</p>
          {total ? (
            <span className="progress-dots" aria-hidden="true">
              {Array.from({ length: total }, (_, i) => (
                <span key={i} className="progress-dot" data-done={i < answered} />
              ))}
            </span>
          ) : null}
        </section>
      );
    }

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

interface DoneCardProps {
  elder: Elder;
  today: CheckResult | null;
  total: number | null;
  onDetail: () => void;
}

/**
 * 완료 · 부분 완료 (G-09 · G-09f): 시각 · 길이, 오늘 판정, 한 줄 요약, 살펴볼 질문 3개.
 * 부분 완료는 "N개 중 M개 답하셨어요"를 제목으로, 묻지 못한 · 알아듣지 못한 질문은 한 줄로 묶는다.
 */
function DoneCard({ elder, today, total, onDetail }: DoneCardProps) {
  const partial = elder.todayStatus === SessionStatus.PARTIAL;
  const verdict = elder.todayResult ? RESULT_LABEL[elder.todayResult] : null;
  const answers = today?.answers ?? [];
  const oneLine = today?.oneLine ?? elder.todayOneLine;
  const answeredCount = answers.filter((a) => !isUnheard(a)).length;
  const counted = partial && today && total ? ofTotal(answeredCount, total) : '';
  const title = counted ? `${counted} 답하셨어요` : (oneLine ?? (partial ? '중간에 끝났어요' : '오늘 안부를 마쳤어요'));

  const rows = partial ? answers.filter((a) => !isUnheard(a)) : answers;
  const unheard = partial ? answers.filter(isUnheard).map((a) => CATEGORY_LABEL[a.category].label) : [];
  const notAsked = partial && total ? Math.max(0, total - answers.length) : 0;
  if (notAsked > 0) unheard.push(`묻지 못한 ${notAsked}개`);

  return (
    <section className="card">
      <p className="card-meta" data-tone={partial ? undefined : 'normal'}>
        <Icon name={partial ? 'clock' : 'check-circle-fill'} size={16} />
        {partial ? '부분 완료' : '완료'}
        {counted && ` · ${counted}`}
        {today?.startedAt && ` · ${formatClock(today.startedAt)}`}
        {today?.durationSec != null && ` · ${formatDuration(Math.max(1, Math.round(today.durationSec / 60)))}`}
      </p>
      <h2 className="card-title">{title}</h2>
      {counted && oneLine && <p className="card-sub">{oneLine}</p>}
      {verdict && (
        <span className="verdict" data-tone={verdict.tone}>
          {verdict.tone === 'danger' && <Icon name="warning-circle-fill" size={16} />}
          {verdict.label}
        </span>
      )}

      {answers.length > 0 ? (
        <>
          <ul className="home-answers">
            {bySeverity(rows)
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
            {unheard.length > 0 && (
              <li>
                <span className="answer-icon">
                  <Icon name="info" size={18} />
                </span>
                <span className="home-answer-category">{unheard.join(' · ')}</span>
                <span className="verdict" data-tone="unconfirmed">
                  {RESULT_LABEL[QuestionResult.UNCONFIRMED].label}
                </span>
              </li>
            )}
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
