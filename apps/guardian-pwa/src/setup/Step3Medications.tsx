// G-04 설정 3/6 — 드시는 약 (G-04b 약 추가 시트, G-04c 수정 시트).
// 계약은 약 이름 목록만 받는다. 목업의 드시는 시간 · '질문에 약 이름 넣기'는 넣지 않는다.
import { Button, Icon } from '@anbu/ui';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { BottomSheet, Segmented } from '../components/choice';
import { TextField } from '../components/form';
import { useSetupDraft } from './draft';
import { StepLayout } from './StepLayout';

/** 백엔드 검증과 같은 한도 */
const MAX_MEDICATIONS = 10;
const MAX_NAME = 40;

const HAS_OPTIONS = [
  { value: 'yes', label: '있어요' },
  { value: 'no', label: '없어요' },
] as const;

/** 시트 상태: 닫힘 / 새로 추가 / n번째 수정 */
type Sheet = null | { index: number | null; name: string };

export function Step3Medications() {
  const navigate = useNavigate();
  const { draft, update } = useSetupDraft();
  const [sheet, setSheet] = useState<Sheet>(null);
  const meds = draft.medications;
  const editIndex = sheet?.index ?? null;

  const save = () => {
    if (!sheet) return;
    const name = sheet.name.trim();
    const next = [...meds];
    if (sheet.index === null) next.push(name);
    else next[sheet.index] = name;
    update({ medications: next });
    setSheet(null);
  };

  const remove = (index: number) => {
    update({ medications: meds.filter((_, i) => i !== index) });
    setSheet(null);
  };

  return (
    <StepLayout
      step={3}
      title={'드시는 약이\n있나요?'}
      canNext={!draft.hasMedications || meds.length > 0}
      onNext={() => navigate('/setup/4')}
      footer={
        <p className="info-line">
          <Icon name="info" size={16} />
          드셨는지만 여쭤봐요. 권하지는 않아요
        </p>
      }
    >
      <Segmented
        value={draft.hasMedications ? 'yes' : 'no'}
        options={HAS_OPTIONS}
        onChange={(v) => update({ hasMedications: v === 'yes' })}
      />

      {draft.hasMedications && (
        <ul className="list">
          {meds.map((name, i) => (
            <li key={`${name}-${i}`}>
              <button type="button" className="list-row" onClick={() => setSheet({ index: i, name })}>
                <span className="list-icon">
                  <Icon name="pill-fill" size={22} />
                </span>
                <span className="list-text">{name}</span>
                <Icon name="caret-right" size={20} className="list-caret" />
              </button>
            </li>
          ))}
          {meds.length < MAX_MEDICATIONS && (
            <li>
              <button type="button" className="list-row muted" onClick={() => setSheet({ index: null, name: '' })}>
                <span className="list-icon">
                  <Icon name="plus" size={20} />
                </span>
                <span className="list-text">약 추가</span>
              </button>
            </li>
          )}
        </ul>
      )}

      {sheet && (
        <BottomSheet title={sheet.index === null ? '약 추가' : '약 수정'} onClose={() => setSheet(null)}>
          <TextField
            label="약 이름"
            placeholder="관절약"
            maxLength={MAX_NAME}
            autoFocus
            value={sheet.name}
            onChange={(e) => setSheet({ ...sheet, name: e.target.value })}
          />
          <div className="sheet-buttons">
            {editIndex !== null && (
              <Button variant="danger-secondary" block={false} onClick={() => remove(editIndex)}>
                삭제
              </Button>
            )}
            <Button block={false} disabled={!sheet.name.trim()} onClick={save}>
              {sheet.index === null ? '추가' : '저장'}
            </Button>
          </div>
        </BottomSheet>
      )}
    </StepLayout>
  );
}
