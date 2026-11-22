// G-07 설정 5/6 — 이렇게 여쭤볼게요 (G-07b 질문 추가 시트).
// 계약은 직접 질문 문장 목록만 받는다. 목업의 대답 형식(네·아니요/자유) · '아니요면 알림'은 넣지 않는다.
import { Button, Icon } from '@anbu/ui';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { BottomSheet } from '../components/choice';
import { TextField } from '../components/form';
import { useSetupDraft } from './draft';
import {
  BASE_QUESTIONS,
  DISEASE_QUESTION,
  MAX_CUSTOM_LENGTH,
  MAX_CUSTOM_QUESTIONS,
  estimateMinutes,
  totalQuestions,
} from './questions';
import { StepLayout } from './StepLayout';

type Sheet = null | { index: number | null; text: string };

export function Step5Questions() {
  const navigate = useNavigate();
  const { draft, update } = useSetupDraft();
  const [sheet, setSheet] = useState<Sheet>(null);
  const custom = draft.customQuestions;
  const editIndex = sheet?.index ?? null;
  const total = totalQuestions(draft);

  const save = () => {
    if (!sheet) return;
    const next = [...custom];
    if (sheet.index === null) next.push(sheet.text.trim());
    else next[sheet.index] = sheet.text.trim();
    update({ customQuestions: next });
    setSheet(null);
  };

  const remove = (index: number) => {
    update({ customQuestions: custom.filter((_, i) => i !== index) });
    setSheet(null);
  };

  return (
    <StepLayout
      step={5}
      title={'이렇게\n여쭤볼게요'}
      lead="문장은 AI가 매번 자연스럽게 바꿔요"
      canNext
      onNext={() => navigate('/setup/6')}
      footer={
        <p className="summary-pill">
          <Icon name="clock" size={16} />
          모두 {total}개 · 약 {estimateMinutes(total)}분
        </p>
      }
    >
      <section>
        <h2 className="group-label">기본 {BASE_QUESTIONS.length}</h2>
        <ul className="base-questions">
          {BASE_QUESTIONS.map((q) => (
            <li key={q.category}>
              <span className="base-icon">
                <Icon name={q.icon} size={24} />
              </span>
              {q.label}
            </li>
          ))}
        </ul>
      </section>

      {draft.diseases.length > 0 && (
        <section>
          <h2 className="group-label">병 {draft.diseases.length}</h2>
          <ul className="list">
            {draft.diseases.map((d) => (
              <li key={d} className="list-row static">
                <span className="list-icon">
                  <Icon name="heartbeat-fill" size={22} />
                </span>
                <span className="list-text">
                  {DISEASE_QUESTION[d].label}
                  <small>{DISEASE_QUESTION[d].question}</small>
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section>
        <h2 className="group-label">
          직접 {custom.length}/{MAX_CUSTOM_QUESTIONS}
        </h2>
        <ul className="list">
          {custom.map((text, i) => (
            <li key={`${text}-${i}`}>
              <button type="button" className="list-row" onClick={() => setSheet({ index: i, text })}>
                <span className="list-icon">
                  <Icon name="chat-teardrop-text" size={22} />
                </span>
                <span className="list-text">{text}</span>
                <Icon name="caret-right" size={20} className="list-caret" />
              </button>
            </li>
          ))}
          {custom.length < MAX_CUSTOM_QUESTIONS && (
            <li>
              <button type="button" className="list-row muted" onClick={() => setSheet({ index: null, text: '' })}>
                <span className="list-icon">
                  <Icon name="plus" size={20} />
                </span>
                <span className="list-text">질문 추가</span>
              </button>
            </li>
          )}
        </ul>
      </section>

      {sheet && (
        <BottomSheet title={sheet.index === null ? '질문 추가' : '질문 수정'} onClose={() => setSheet(null)}>
          <p className="lead sheet-lead">적은 문장 그대로 매번 여쭤봐요</p>
          <TextField
            label="질문"
            placeholder="산책은 다녀오셨어요?"
            maxLength={MAX_CUSTOM_LENGTH}
            hint={`${sheet.text.length} / ${MAX_CUSTOM_LENGTH}`}
            autoFocus
            value={sheet.text}
            onChange={(e) => setSheet({ ...sheet, text: e.target.value })}
          />
          <div className="sheet-buttons">
            {editIndex !== null && (
              <Button variant="danger-secondary" block={false} onClick={() => remove(editIndex)}>
                삭제
              </Button>
            )}
            <Button block={false} disabled={!sheet.text.trim()} onClick={save}>
              {sheet.index === null ? '추가' : '저장'}
            </Button>
          </div>
        </BottomSheet>
      )}
    </StepLayout>
  );
}
