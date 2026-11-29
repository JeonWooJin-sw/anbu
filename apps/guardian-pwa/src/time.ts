// 시간 도우미. 안부 시각(callTime 'HH:mm')은 한국 시간이고, 화면도 한국 시간으로 보여 준다 (03 §1).
const seoulClock = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Seoul',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

/** 지금 한국 시각을 하루 중 몇 분째인지로 (0~1439) */
function seoulMinutesNow(now = new Date()): number {
  const [h = 0, m = 0] = seoulClock.format(now).split(':').map(Number);
  return h * 60 + m;
}

const toMinutes = (callTime: string) => {
  const [h = 0, m = 0] = callTime.split(':').map(Number);
  return h * 60 + m;
};

/** 오늘 안부 시각까지 남은 분. 이미 지났으면 null */
export function minutesUntil(callTime: string, now = new Date()): number | null {
  const left = toMinutes(callTime) - seoulMinutesNow(now);
  return left > 0 ? left : null;
}

/** 오늘 안부 시각이 아직 안 지났으면 '오늘', 지났으면 '내일' */
export const nextCallDay = (callTime: string, now = new Date()) =>
  minutesUntil(callTime, now) === null ? '내일' : '오늘';

/** 분 → "32분" · "2시간" · "2시간 5분" */
export function formatDuration(minutes: number): string {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  if (h === 0) return `${m}분`;
  return m === 0 ? `${h}시간` : `${h}시간 ${m}분`;
}

const seoulDate = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit' });
const seoulDateTitle = new Intl.DateTimeFormat('ko-KR', { timeZone: 'Asia/Seoul', month: 'long', day: 'numeric', weekday: 'long' });
const seoulClockKo = new Intl.DateTimeFormat('ko-KR', { timeZone: 'Asia/Seoul', hour: 'numeric', minute: '2-digit' });

/** 오늘 한국 날짜 'YYYY-MM-DD' (결과 조회 date 파라미터) */
export const seoulToday = (now = new Date()) => seoulDate.format(now);

/** 'YYYY-MM-DD' → "11월 4일 수요일" */
export const formatDateTitle = (date: string) => seoulDateTitle.format(new Date(`${date}T12:00:00+09:00`));

/** UTC 시각 → 한국 시각 "오전 9:12" */
export const formatClock = (iso: string) => seoulClockKo.format(new Date(iso));

/** 'YYYY-MM-DD'에 n일을 더한다 (날짜만 계산하므로 UTC로 셈해도 된다) */
export function addDays(date: string, n: number): string {
  const d = new Date(`${date}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
}

/** 그 날짜가 든 주의 월요일~일요일 'YYYY-MM-DD' 7개 (목업 G-09 이번 주 줄) */
export function weekDates(date: string): string[] {
  const mondayOffset = (new Date(`${date}T00:00:00Z`).getUTCDay() + 6) % 7; // 월 0 … 일 6
  return Array.from({ length: 7 }, (_, i) => addDays(date, i - mondayOffset));
}

export const WEEKDAYS = ['월', '화', '수', '목', '금', '토', '일'] as const;

/** 'YYYY-MM' 달력 칸: 그 달 1일이 든 주 월요일부터 말일이 든 주 일요일까지 (목업 G-11) */
export function monthGrid(month: string): string[] {
  const first = `${month}-01`;
  const start = weekDates(first)[0] ?? first;
  const last = addDays(`${addMonths(month, 1)}-01`, -1);
  const end = weekDates(last)[6] ?? last;
  const days: string[] = [];
  for (let d = start; d <= end; d = addDays(d, 1)) days.push(d);
  return days;
}

/** 'YYYY-MM'에 n달을 더한다 */
export function addMonths(month: string, n: number): string {
  const d = new Date(`${month}-01T00:00:00Z`);
  d.setUTCMonth(d.getUTCMonth() + n);
  return d.toISOString().slice(0, 7);
}
