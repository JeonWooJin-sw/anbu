// /setup/:step → 단계 화면. 등록(2/6) 전에는 3/6부터 들어갈 수 없다.
import { Link, Navigate, useParams } from 'react-router';
import { useSetupDraft } from './draft';
import { SETUP_STEPS } from './StepLayout';
import { Step1Info } from './Step1Info';
import { Step2Health } from './Step2Health';
import { Step3Medications } from './Step3Medications';

export function SetupStep() {
  const step = Number(useParams().step);
  const { draft } = useSetupDraft();

  if (!Number.isInteger(step) || step < 1 || step > SETUP_STEPS) return <Navigate to="/setup/1" replace />;
  if (step >= 3 && !draft.elderId) return <Navigate to="/setup/1" replace />;

  switch (step) {
    case 1:
      return <Step1Info />;
    case 2:
      return <Step2Health />;
    case 3:
      return <Step3Medications />;
    default:
      return <PendingStep step={step} />;
  }
}

/** 4~6단계는 다음 PR에서 채운다 */
function PendingStep({ step }: { step: number }) {
  return (
    <main className="page">
      <h1>
        설정 {step}/{SETUP_STEPS}
      </h1>
      <Link to={`/setup/${step - 1}`}>이전</Link>{' '}
      <Link to={step < SETUP_STEPS ? `/setup/${step + 1}` : '/home'}>{step < SETUP_STEPS ? '다음' : '완료'}</Link>
    </main>
  );
}
