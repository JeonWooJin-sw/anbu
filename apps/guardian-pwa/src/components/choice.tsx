// 고르기 컴포넌트: 칩 · 둘 중 하나 · 바텀시트. 수치는 화면 목업(보호자 앱 v2) 그대로.
import { Icon } from '@anbu/ui';
import { useEffect, type ReactNode } from 'react';
import { createPortal } from 'react-dom';

/** 알약 모양 칩 (높이 40). 고르면 초록 + 체크 */
export function Chip({ selected, onClick, children }: { selected: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button type="button" className="chip" aria-pressed={selected} onClick={onClick}>
      {selected && <Icon name="check" size={16} />}
      {children}
    </button>
  );
}

/** 둘 중 하나 고르기 (예: 있어요 / 없어요). 회색 바탕 위 고른 쪽만 흰색 */
export function Segmented<T extends string>({
  value,
  options,
  onChange,
}: {
  value: T;
  options: readonly { value: T; label: string }[];
  onChange: (value: T) => void;
}) {
  return (
    <div className="segmented" role="radiogroup">
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          role="radio"
          aria-checked={value === o.value}
          className="segmented-item"
          onClick={() => onChange(o.value)}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

/**
 * 아래에서 올라오는 시트. 바깥(어두운 곳)을 누르거나 Esc를 누르면 닫힌다.
 * body에 바로 그려서, 시트 안에서 Enter를 눌러도 뒤 화면의 폼이 제출되지 않는다.
 */
export function BottomSheet({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return createPortal(
    <div className="sheet-backdrop" onClick={onClose}>
      <div
        className="sheet"
        role="dialog"
        aria-modal="true"
        aria-label={title}
        onClick={(e) => e.stopPropagation()}
      >
        <span className="sheet-handle" aria-hidden="true" />
        <h2 className="sheet-title">{title}</h2>
        {children}
      </div>
    </div>,
    document.body,
  );
}
