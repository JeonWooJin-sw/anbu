// /setup/:step → 단계 화면. 등록(2/6) 전에는 3/6부터, 안부 시간(4/6) 전에는 5/6부터 들어갈 수 없다.
import { Navigate, useParams } from 'react-router';
import { useSetupDraft } from './draft';
import { SETUP_STEPS } from './StepLayout';
import { Step1Info } from './Step1Info';
import { Step2Health } from './Step2Health';
import { Step3Medications } from './Step3Medications';
import { Step4CallTime } from './Step4CallTime';
import { Step5Questions } from './Step5Questions';
import { Step6Confirm } from './Step6Confirm';

const STEPS = [Step1Info, Step2Health, Step3Medications, Step4CallTime, Step5Questions, Step6Confirm];

export function SetupStep() {
  const step = Number(useParams().step);
  const { draft } = useSetupDraft();

  if (!Number.isInteger(step) || step < 1 || step > SETUP_STEPS) return <Navigate to="/setup/1" replace />;
  if (step >= 3 && !draft.elderId) return <Navigate to="/setup/1" replace />;
  if (step >= 5 && !draft.callTime) return <Navigate to="/setup/4" replace />;

  const Step = STEPS[step - 1] ?? Step1Info;
  return <Step />;
}
