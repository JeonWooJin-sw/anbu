// G-05 설정 4/6 — 언제 여쭤볼까요? 하루 1번 (계약 callTime HH:mm, 한국 시간).
// 목업의 '한 번 더(하루 2번)'는 계약이 하루 1회라 넣지 않는다.
import { Icon } from '@anbu/ui';
import { useNavigate } from 'react-router';
import { useSetupDraft } from './draft';
import { estimateMinutes, totalQuestions } from './questions';
import { StepLayout } from './StepLayout';

const DEFAULT_TIME = '09:00';
const HOURS = Array.from({ length: 12 }, (_, i) => i + 1); // 1~12
const MINUTES = Array.from({ length: 6 }, (_, i) => i * 10); // 0, 10, …, 50

/** 'HH:mm'(24시간) ↔ 오전/오후 · 시 · 분 */
function split(time: string) {
  const [h = 9, m = 0] = time.split(':').map(Number);
  return { pm: h >= 12, hour: h % 12 === 0 ? 12 : h % 12, minute: m - (m % 10) };
}
function join(pm: boolean, hour: number, minute: number) {
  const h = (hour % 12) + (pm ? 12 : 0);
  return `${String(h).padStart(2, '0')}:${String(minute).padStart(2, '0')}`;
}

/** 화면 표시용 "오전 9:00" */
export function formatCallTime(time: string) {
  const { pm, hour, minute } = split(time);
  return `${pm ? '오후' : '오전'} ${hour}:${String(minute).padStart(2, '0')}`;
}

export function Step4CallTime() {
  const navigate = useNavigate();
  const { draft, update } = useSetupDraft();
  const time = draft.callTime ?? DEFAULT_TIME;
  const { pm, hour, minute } = split(time);
  const set = (next: Partial<{ pm: boolean; hour: number; minute: number }>) =>
    update({ callTime: join(next.pm ?? pm, next.hour ?? hour, next.minute ?? minute) });

  return (
    <StepLayout
      step={4}
      title="언제 여쭤볼까요?"
      lead="하루 한 번, 정한 시각에 안부 전화를 드려요"
      canNext
      onNext={() => {
        update({ callTime: time }); // 기본값 그대로 넘어가도 저장되게
        navigate('/setup/5');
      }}
      footer={
        <p className="summary-pill">
          <Icon name="clock" size={16} />
          매일 {formatCallTime(time)} · 약 {estimateMinutes(totalQuestions(draft))}분
        </p>
      }
    >
      <div className="time-picker">
        <select aria-label="오전 오후" value={pm ? 'pm' : 'am'} onChange={(e) => set({ pm: e.target.value === 'pm' })}>
          <option value="am">오전</option>
          <option value="pm">오후</option>
        </select>
        <select aria-label="시" value={hour} onChange={(e) => set({ hour: Number(e.target.value) })}>
          {HOURS.map((h) => (
            <option key={h} value={h}>
              {h}
            </option>
          ))}
        </select>
        <span aria-hidden="true">:</span>
        <select aria-label="분" value={minute} onChange={(e) => set({ minute: Number(e.target.value) })}>
          {MINUTES.map((m) => (
            <option key={m} value={m}>
              {String(m).padStart(2, '0')}
            </option>
          ))}
        </select>
      </div>
    </StepLayout>
  );
}
