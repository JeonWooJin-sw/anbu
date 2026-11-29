// G-11 기록 — 한 달 달력에 날짜별 안부 점(완료 · 주의 · 확인 필요 · 부분 완료), 고른 날의 요약 → 안부 상세(G-10).
// 점은 기간별 이력(GET .../checks/history, 03 §8.2), 고른 날의 시각 · 길이 · 주의 수는 그날 결과(GET .../checks?date=)에서 읽는다.
// 다음 달은 아직 기록이 없어 넘어가지 않는다. 이력을 못 불러오면 점 없는 달력과 오류 문구만 보인다.
import { Icon } from '@anbu/ui';
import { useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router';
import { guardianApi, type CheckHistory, type CheckResult } from '../api/client';
import { QuestionResult } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { TabBar } from '../components/TabBar';
import { dayMark } from '../results';
import { currentElderId } from '../setup/draft';
import { addMonths, formatClock, formatDateTitle, formatDuration, monthGrid, seoulToday, WEEKDAYS } from '../time';

type Item = CheckHistory['items'][number];

export function HistoryPage() {
  const navigate = useNavigate();
  const elderId = currentElderId.get();
  const today = seoulToday();
  const [month, setMonth] = useState(today.slice(0, 7)); // 'YYYY-MM'
  const [items, setItems] = useState<Item[]>([]);
  const [selected, setSelected] = useState<string | null>(today);
  const [detail, setDetail] = useState<CheckResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  const days = monthGrid(month);

  // 보이는 달력 칸 전체(앞뒤 달 며칠 포함)의 이력을 한 번에 부른다
  const from = days[0] ?? today;
  const to = days[days.length - 1] ?? today;
  useEffect(() => {
    if (!elderId) return;
    let alive = true;
    setError(null);
    guardianApi.getCheckHistory(elderId, from, to).then(
      (r) => alive && setItems(r.items),
      (e: unknown) => {
        if (isUnauthorized(e)) navigate('/login', { replace: true });
        else if (alive) setError(errorMessage(e));
      },
    );
    return () => {
      alive = false;
    };
  }, [elderId, from, to, navigate]);

  const byDate = new Map(items.map((item) => [item.date, item]));
  const selectedItem = selected ? byDate.get(selected) : undefined;
  const selectedMark = selectedItem ? dayMark(selectedItem) : null;
  const selectedTone = selectedMark?.tone; // 끝난 안부인지만 본다 (객체는 그릴 때마다 새로 생긴다)

  // 고른 날이 끝난 안부면 시각 · 길이 · 주의 수를 그날 결과에서 읽는다. 실패하면 이력의 한 줄만 보인다
  useEffect(() => {
    setDetail(null);
    if (!elderId || !selected || !selectedTone) return;
    let alive = true;
    guardianApi.getCheckResult(elderId, selected).then(
      (r) => alive && setDetail(r),
      () => {},
    );
    return () => {
      alive = false;
    };
  }, [elderId, selected, selectedTone]);

  if (!elderId) return <Navigate to="/home" replace />;

  const changeMonth = (n: number) => {
    setMonth(addMonths(month, n));
    setSelected(null);
  };
  const cautions = detail?.answers.filter(
    (a) => a.result === QuestionResult.CAUTION || a.result === QuestionResult.DANGER,
  ).length;

  return (
    <main className="page">
      <header className="home-header">
        <h1>기록</h1>
      </header>
      <div className="history-body">
        <div className="month-head">
          <h2>{`${Number(month.slice(0, 4))}년 ${Number(month.slice(5))}월`}</h2>
          <button type="button" className="month-move" aria-label="지난달" onClick={() => changeMonth(-1)}>
            <Icon name="caret-left" size={20} />
          </button>
          <button
            type="button"
            className="month-move"
            aria-label="다음 달"
            disabled={month >= today.slice(0, 7)}
            onClick={() => changeMonth(1)}
          >
            <Icon name="caret-right" size={20} />
          </button>
        </div>

        <div className="calendar">
          {WEEKDAYS.map((w) => (
            <span key={w} className="calendar-weekday">
              {w}
            </span>
          ))}
          {days.map((date) => {
            const item = byDate.get(date);
            const mark = item ? dayMark(item) : null;
            const inMonth = date.startsWith(month) && date <= today;
            return (
              <button
                key={date}
                type="button"
                className="calendar-day"
                data-dim={!inMonth}
                aria-pressed={date === selected}
                aria-label={`${formatDateTitle(date)} ${mark?.label ?? ''}`}
                disabled={!mark}
                onClick={() => setSelected(date)}
              >
                <span className="calendar-date">{Number(date.slice(8))}</span>
                <span className="calendar-dot" data-mark={mark?.tone} />
              </button>
            );
          })}
        </div>

        <ul className="calendar-legend">
          <li data-mark="done">완료</li>
          <li data-mark="caution">주의</li>
          <li data-mark="missed">확인 필요</li>
          <li data-mark="partial">부분 완료</li>
        </ul>

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        {selected && selectedItem && selectedMark && (
          <button type="button" className="history-day" onClick={() => navigate(`/result/${selected}`)}>
            <span className="history-day-text">
              <span className="card-meta">
                {formatDateTitle(selected)}
                {detail?.startedAt && ` · ${formatClock(detail.startedAt)}`}
                {detail?.durationSec != null && ` · ${formatDuration(Math.max(1, Math.round(detail.durationSec / 60)))}`}
              </span>
              <strong>{selectedItem.oneLine ?? selectedMark.label}</strong>
              {!!cautions && <span className="history-day-caution">주의 {cautions}</span>}
            </span>
            <Icon name="caret-right" size={20} />
          </button>
        )}
      </div>
      <TabBar />
    </main>
  );
}
