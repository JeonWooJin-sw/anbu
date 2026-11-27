// G-02 설정 1/6 — 어떤 분의 안부를 챙길까요? (이름 · 내 전화번호)
// 목업의 호칭 · 관계는 계약에 없어서 넣지 않는다.
import { useNavigate } from 'react-router';
import { TextField } from '../components/form';
import { useSetupDraft } from './draft';
import { StepLayout, useEditMode } from './StepLayout';

/** 백엔드 검증과 같은 규칙: 숫자와 -만, 9~20자 */
const PHONE = /^[0-9-]{9,20}$/;
const MAX_NAME = 40;

export function Step1Info() {
  const navigate = useNavigate();
  const { draft, update } = useSetupDraft();
  const editing = useEditMode() !== null; // 이름은 설정 저장(PUT)에 없어 고칠 수 없다
  const phoneInvalid = draft.guardianPhone.length > 0 && !PHONE.test(draft.guardianPhone);
  const canNext = draft.name.trim().length > 0 && PHONE.test(draft.guardianPhone);

  return (
    <StepLayout step={1} title={'어떤 분의 안부를\n챙길까요?'} canNext={canNext} onNext={() => navigate('/setup/2')}>
      <TextField
        label="화면에 보일 이름"
        placeholder="어머니"
        maxLength={MAX_NAME}
        disabled={editing}
        hint={editing ? '이름은 바꿀 수 없어요' : undefined}
        value={draft.name}
        onChange={(e) => update({ name: e.target.value })}
      />
      <TextField
        label="내 전화번호"
        type="tel"
        inputMode="tel"
        autoComplete="tel"
        placeholder="010-1234-5678"
        hint="어르신 폰의 전화 버튼에 써요"
        error={phoneInvalid ? '숫자와 -만 9자 이상 입력해 주세요' : null}
        value={draft.guardianPhone}
        onChange={(e) => update({ guardianPhone: e.target.value.trim() })}
      />
    </StepLayout>
  );
}
