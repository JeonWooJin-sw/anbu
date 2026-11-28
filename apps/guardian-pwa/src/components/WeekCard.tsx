// G-09 홈 이번 주 줄 — 월~일 칸에 그날 안부 표시(기간별 이력 GET .../checks/history, 03 §8.2).
// 끝난 날을 누르면 그날 안부 상세로 간다. 이력을 못 불러와도 빈 칸으로 보인다(나머지 홈은 그대로).
import { Icon, type IconName } from '@anbu/ui';
import type { CheckHistory } from '../api/client';
import { dayMark, type DayMark } from '../results';
import { WEEKDAYS, weekDates } from '../time';

const MARK_ICON: Record<DayMark['tone'], IconName> = {
  done: 'check',
  caution: 'check',
  partial: 'minus',
  missed: 'x',
};

type Props = { today: string; items: CheckHistory['items']; onOpen: (date: string) => void };

export function WeekCard({ today, items, onOpen }: Props) {
  const byDate = new Map(items.map((item) => [item.date, item]));

  return (
    <section className="card">
      <p className="card-meta">이번 주</p>
      <ol className="week">
        {weekDates(today).map((date, i) => {
          const item = byDate.get(date);
          const mark = item ? dayMark(item) : null;
          const isToday = date === today;
          return (
            <li key={date}>
              <span className="week-day" data-today={isToday}>
                {WEEKDAYS[i]}
              </span>
              <button
                type="button"
                className="week-dot"
                data-mark={mark?.tone}
                data-today={isToday}
                disabled={!mark}
                aria-label={`${WEEKDAYS[i]}요일 ${mark?.label ?? (isToday ? '오늘' : '안부 없음')}`}
                onClick={() => onOpen(date)}
              >
                {mark && <Icon name={MARK_ICON[mark.tone]} size={16} />}
              </button>
            </li>
          );
        })}
      </ol>
    </section>
  );
}
