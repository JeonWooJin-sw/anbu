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
