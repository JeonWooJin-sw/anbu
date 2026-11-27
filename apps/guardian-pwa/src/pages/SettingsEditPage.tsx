// G-13 설정 고치기 — /settings/edit/:step. 설정 단계 화면(1~5)을 저장된 값으로 채워 연다.
// 정보 · 건강 · 약은 1→2→3, 안부 시간은 4, 질문은 5. 묶음의 마지막 단계에서 [저장] → PUT .../settings → 설정 화면.
import { useEffect, useState } from 'react';
import { Navigate, useNavigate, useParams } from 'react-router';
import { guardianApi, type ElderSettings } from '../api/client';
import { errorMessage, isUnauthorized } from '../auth';
import { currentElderId, SetupDraftProvider, useSetupDraft, type SetupDraft } from '../setup/draft';
import { Step1Info } from '../setup/Step1Info';
import { Step2Health } from '../setup/Step2Health';
import { Step3Medications } from '../setup/Step3Medications';
import { Step4CallTime } from '../setup/Step4CallTime';
import { Step5Questions } from '../setup/Step5Questions';
import { EditModeContext } from '../setup/StepLayout';

const STEPS = [Step1Info, Step2Health, Step3Medications, Step4CallTime, Step5Questions];
/** 단계 → 같이 고치는 묶음의 처음 · 끝 */
const sectionOf = (step: number) => (step <= 3 ? { first: 1, last: 3 } : { first: step, last: step });

/** 저장된 설정 → 설정 단계 초안 */
const toDraft = (s: ElderSettings): SetupDraft => ({
  name: s.name,
  guardianPhone: s.guardianPhone,
  diseases: [...s.diseases],
  consent: true, // 처음 설정 때 이미 동의했다
  hasMedications: s.medications.length > 0,
  medications: [...s.medications],
  callTime: s.callTime,
  customQuestions: [...s.customQuestions],
  elderId: s.elderId,
  linkCode: s.linkCode,
});

export function SettingsEditPage() {
  const navigate = useNavigate();
  const step = Number(useParams().step);
  const elderId = currentElderId.get();
  const [initial, setInitial] = useState<SetupDraft | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!elderId) return;
    guardianApi.getSettings(elderId).then(
      (s) => setInitial(toDraft(s)),
      (e: unknown) => (isUnauthorized(e) ? navigate('/login', { replace: true }) : setError(errorMessage(e))),
    );
  }, [elderId, navigate]);

  if (!elderId || !Number.isInteger(step) || step < 1 || step > STEPS.length) return <Navigate to="/settings" replace />;
  if (error) {
    return (
      <main className="page">
        <p className="form-error page-body" role="alert">
          {error}
        </p>
      </main>
    );
  }
  if (!initial) return <main className="page" aria-busy="true" />;

  // 묶음 안에서 단계를 오가도 고친 값이 남도록 초안은 이 화면에 하나만 둔다
  return (
    <SetupDraftProvider initial={initial}>
      <EditStep step={step} />
    </SetupDraftProvider>
  );
}

function EditStep({ step }: { step: number }) {
  const navigate = useNavigate();
  const { draft } = useSetupDraft();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const save = async () => {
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
      navigate('/settings', { replace: true });
    } catch (e) {
      if (isUnauthorized(e)) navigate('/login', { replace: true });
      else setError(errorMessage(e)); // 고친 값은 그대로 두고 다시 누를 수 있다
    } finally {
      setBusy(false);
    }
  };

  const Step = STEPS[step - 1] ?? Step1Info;
  return (
    <EditModeContext.Provider value={{ ...sectionOf(step), busy, error, save: () => void save() }}>
      <Step />
    </EditModeContext.Provider>
  );
}
