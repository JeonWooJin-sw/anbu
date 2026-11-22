// 설정 단계 공통 틀: 맨 위 줄(뒤로 · n/6) + 제목 + 내용 + 아래 [다음] 버튼
import { Button } from '@anbu/ui';
import type { FormEvent, ReactNode } from 'react';
import { useNavigate } from 'react-router';
import { TopBar } from '../components/form';

export const SETUP_STEPS = 6;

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
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (canNext && !busy) onNext();
  };

  return (
    <main className="page">
      <TopBar onBack={step > 1 ? () => navigate(`/setup/${step - 1}`) : undefined} right={`${step}/${SETUP_STEPS}`} />
      <form className="page-body" onSubmit={submit} noValidate>
        <h1 className="title">{title}</h1>
        {lead && <p className="lead">{lead}</p>}
        <div className="step-content">{children}</div>
        <div className="fill" />
        {footer}
        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}
        <Button type="submit" disabled={!canNext || busy}>
          {nextLabel}
        </Button>
      </form>
    </main>
  );
}
