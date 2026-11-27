// G-05 설정 4/6 — 언제 여쭤볼까요? 하루 1번 (계약 callTime HH:mm, 한국 시간).
// 목업의 '한 번 더(하루 2번)'는 계약이 하루 1회라 넣지 않는다.
import { Icon } from '@anbu/ui';
import { useNavigate } from 'react-router';
import { useSetupDraft } from './draft';
import { estimateMinutes, totalQuestions } from './questions';
import { StepLayout } from './StepLayout';
import { Wheel } from './Wheel';

const DEFAULT_TIME = '09:00';
const AMPM = [
  { value: 'am', text: '오전' },
  { value: 'pm', text: '오후' },
] as const;
const HOURS = Array.from({ length: 12 }, (_, i) => ({ value: i + 1, text: String(i + 1) })); // 1~12
const MINUTES = Array.from({ length: 6 }, (_, i) => ({ value: i * 10, text: String(i * 10).padStart(2, '0') })); // 00~50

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
      <div className="time-wheel">
        <Wheel label="오전 오후" items={AMPM} value={pm ? 'pm' : 'am'} onChange={(v) => set({ pm: v === 'pm' })} />
        <Wheel label="시" items={HOURS} value={hour} onChange={(h) => set({ hour: h })} />
        <span className="time-colon" aria-hidden="true">
          :
        </span>
        <Wheel label="분" items={MINUTES} value={minute} onChange={(m) => set({ minute: m })} />
      </div>
    </StepLayout>
  );
}
