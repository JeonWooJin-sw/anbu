// G-06 설정 6/6 — 시작 전에 확인해 주세요. [시작하기]에서 안부 설정을 저장한다 (PUT .../settings).
// 저장하면 폰 연결 화면으로 가고 보관한 입력값을 지운다. 연결 번호는 그 화면에서 설정 조회로 다시 받는다.
import { Icon } from '@anbu/ui';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { guardianApi } from '../api/client';
import { errorMessage, isUnauthorized } from '../auth';
import { useSetupDraft } from './draft';
import { StepLayout } from './StepLayout';

/** 목업 G-06 고지 문구 그대로 (국외 이전 · 보관 기간 · 서비스 한계) */
const NOTICES = [
  'AI가 질문하고 대답을 정리해요',
  '음성은 해외 AI로 보내 글로 바꿔요',
  '녹음 2일, 대화 글 90일 보관해요',
  '진단이나 119 연락은 하지 않아요',
  '수업 프로젝트로 시험 중이에요',
];

export function Step6Confirm() {
  const navigate = useNavigate();
  const { draft, discard } = useSetupDraft();
  const [checked, setChecked] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const start = async () => {
    if (!draft.elderId || !draft.callTime) return;
    setBusy(true);
    setError(null);
    try {
      await guardianApi.saveSettings(draft.elderId, {
        callTime: draft.callTime,
        customQuestions: draft.customQuestions,
        guardianPhone: draft.guardianPhone,
        diseases: draft.diseases,
        medications: draft.hasMedications ? draft.medications : [],
      });
      navigate('/link', { replace: true });
      discard();
    } catch (e) {
      if (isUnauthorized(e)) return navigate('/login', { replace: true });
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <StepLayout
      step={6}
      title={'시작 전에\n확인해 주세요'}
      canNext={checked}
      busy={busy}
      error={error}
      nextLabel="시작하기"
      onNext={start}
      footer={
        <p className="info-line">
          <Icon name="info" size={16} />
          {draft.name || '어르신'} 동의는 {draft.name || '어르신'} 폰에서 따로 받아요
        </p>
      }
    >
      <label className="confirm-all">
        <input type="checkbox" className="check-input" checked={checked} onChange={(e) => setChecked(e.target.checked)} />
        <span className="check-box" aria-hidden="true">
          <Icon name="check" size={16} />
        </span>
        모두 확인했어요
      </label>
      <ul className="notices">
        {NOTICES.map((text) => (
          <li key={text}>
            <Icon name="check" size={20} />
            {text}
          </li>
        ))}
      </ul>
    </StepLayout>
  );
}
