// 설정 단계 공통 틀: 맨 위 줄(뒤로 · n/6) + 제목 + 내용 + 아래 [다음] 버튼
// 고치기 모드(EditMode 안)에서는 n/6을 숨기고, 묶음의 마지막 단계 버튼이 [저장]이 된다.
import { Button } from '@anbu/ui';
import { createContext, useContext, type FormEvent, type ReactNode } from 'react';
import { useNavigate } from 'react-router';
import { TopBar } from '../components/form';

export const SETUP_STEPS = 6;

/** 설정 고치기: 이 묶음의 단계 범위와 저장 */
export interface EditMode {
  first: number;
  last: number;
  busy: boolean;
  /** 저장 실패 문구 */
  error: string | null;
  save: () => void;
}

export const EditModeContext = createContext<EditMode | null>(null);
export const useEditMode = () => useContext(EditModeContext);

interface StepLayoutProps {
  step: number;
  title: string;
  lead?: string;
  /** [다음]을 누를 수 있는지 */
  canNext: boolean;
  busy?: boolean;
  error?: string | null;
  nextLabel?: string;
  onNext: () => void;
  /** 버튼 바로 위에 붙는 것 (예: 동의 체크, 안내 줄) */
  footer?: ReactNode;
  children: ReactNode;
}

export function StepLayout({
  step,
  title,
  lead,
  canNext,
  busy = false,
  error,
  nextLabel = '다음',
  onNext,
  footer,
  children,
}: StepLayoutProps) {
  const navigate = useNavigate();
  const edit = useEditMode();
  const saving = edit?.busy ?? false;
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (!canNext || busy || saving) return;
    if (!edit) onNext();
    else if (step < edit.last) navigate(`/settings/edit/${step + 1}`);
    else edit.save();
  };

  const back = edit
    ? () => navigate(step > edit.first ? `/settings/edit/${step - 1}` : '/settings')
    : step > 1
      ? () => navigate(`/setup/${step - 1}`)
      : undefined;

  return (
    <main className="page">
      <TopBar onBack={back} right={edit ? undefined : `${step}/${SETUP_STEPS}`} />
      <form className="page-body" onSubmit={submit} noValidate>
        <h1 className="title">{title}</h1>
        {lead && <p className="lead">{lead}</p>}
        <div className="step-content">{children}</div>
        <div className="fill" />
        {footer}
        {(error ?? edit?.error) && (
          <p className="form-error" role="alert">
            {error ?? edit?.error}
          </p>
        )}
        <Button type="submit" disabled={!canNext || busy || saving}>
          {edit && step === edit.last ? '저장' : nextLabel}
        </Button>
      </form>
    </main>
  );
}
