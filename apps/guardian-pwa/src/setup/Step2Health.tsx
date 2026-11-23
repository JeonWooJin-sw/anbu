// G-03 설정 2/6 — 앓고 계신 병 · 건강 정보 동의. [다음]에서 고령자를 등록한다 (Q-28).
// 계약상 병은 3종(고혈압 · 당뇨 · 관절염)이고 1개 이상 골라야 등록된다. 목업의 다른 병 · 없음 · 생활 · 메모는 넣지 않는다.
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { guardianApi } from '../api/client';
import { Disease as DISEASE } from '../api/generated/enums';
import { errorMessage, isUnauthorized } from '../auth';
import { Chip } from '../components/choice';
import { CheckRow } from '../components/form';
import { currentElderId, useSetupDraft, type Disease } from './draft';
import { StepLayout } from './StepLayout';

export const DISEASE_LABEL: Record<Disease, string> = {
  [DISEASE.HYPERTENSION]: '고혈압',
  [DISEASE.DIABETES]: '당뇨',
  [DISEASE.ARTHRITIS]: '관절염',
};

export function Step2Health() {
  const navigate = useNavigate();
  const { draft, update } = useSetupDraft();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const toggle = (d: Disease) =>
    update({ diseases: draft.diseases.includes(d) ? draft.diseases.filter((x) => x !== d) : [...draft.diseases, d] });

  const next = async () => {
    // 이미 등록했으면 다시 등록하지 않는다. 바뀐 병은 6/6 설정 저장 때 같이 보낸다
    if (draft.elderId) return navigate('/setup/3');
    setBusy(true);
    setError(null);
    try {
      const res = await guardianApi.registerElder({
        name: draft.name.trim(),
        guardianPhone: draft.guardianPhone,
        diseases: draft.diseases,
        consent: true,
      });
      update({ elderId: res.elderId, linkCode: res.linkCode });
      currentElderId.set(res.elderId);
      navigate('/setup/3');
    } catch (e) {
      if (isUnauthorized(e)) return navigate('/login', { replace: true });
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <StepLayout
      step={2}
      title={'앓고 계신 병을\n골라 주세요'}
      lead="고른 병마다 질문이 하나 더해져요"
      canNext={draft.diseases.length > 0 && draft.consent}
      busy={busy}
      error={error}
      onNext={next}
      footer={
        <CheckRow checked={draft.consent} onChange={(consent) => update({ consent })} title="건강 정보 수집·이용 동의 (필수)" />
      }
    >
      <div className="chips">
        {Object.values(DISEASE).map((d) => (
          <Chip key={d} selected={draft.diseases.includes(d)} onClick={() => toggle(d)}>
            {DISEASE_LABEL[d]}
          </Chip>
        ))}
      </div>
    </StepLayout>
  );
}
