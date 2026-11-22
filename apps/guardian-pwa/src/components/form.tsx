// 보호자 앱 전용 입력 컴포넌트. 수치는 화면 목업(anbu-screens.html, 보호자 앱 v2) 그대로.
import { Icon } from '@anbu/ui';
import { useId, useState, type InputHTMLAttributes, type ReactNode } from 'react';

interface TextFieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'id'> {
  label: string;
  /** 칸 아래 작은 안내. 예) 8자 이상 */
  hint?: string;
  /** 있으면 빨간 글자로 보여 준다 */
  error?: string | null;
}

/** 이름표 + 회색 입력칸 (높이 52, 둥글기 14). type="password"면 보기 버튼이 붙는다 */
export function TextField({ label, hint, error, type = 'text', ...rest }: TextFieldProps) {
  const id = useId();
  const [reveal, setReveal] = useState(false);
  const isPassword = type === 'password';
  return (
    <div className="field">
      <label className="field-label" htmlFor={id}>
        {label}
      </label>
      <div className="field-box" data-error={Boolean(error)}>
        <input
          id={id}
          type={isPassword && reveal ? 'text' : type}
          aria-invalid={Boolean(error)}
          aria-describedby={hint || error ? `${id}-help` : undefined}
          {...rest}
        />
        {isPassword && (
          <button
            type="button"
            className="field-icon"
            aria-label={reveal ? '비밀번호 숨기기' : '비밀번호 보기'}
            onClick={() => setReveal((v) => !v)}
          >
            <Icon name="eye-slash" size={20} />
          </button>
        )}
      </div>
      {(error || hint) && (
        <p id={`${id}-help`} className="field-help" data-error={Boolean(error)}>
          {error ?? hint}
        </p>
      )}
    </div>
  );
}

interface CheckRowProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  title: ReactNode;
  sub?: string;
  /** [보기]를 누르면 열 주소. 없으면 [보기]를 숨긴다 */
  href?: string;
}

/** 초록 네모 체크 + 제목 · 설명 + [보기] (예: 이용 약관 동의) */
export function CheckRow({ checked, onChange, title, sub, href }: CheckRowProps) {
  const id = useId();
  return (
    <div className="check-row">
      <input
        id={id}
        className="check-input"
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
      />
      <label htmlFor={id} className="check-box" aria-hidden="true">
        <Icon name="check" size={16} />
      </label>
      <label htmlFor={id} className="check-text">
        <span className="check-title">{title}</span>
        {sub && <span className="check-sub">{sub}</span>}
      </label>
      {href && (
        <a className="check-link" href={href} target="_blank" rel="noreferrer">
          보기
        </a>
      )}
    </div>
  );
}

/** 맨 위 줄: 뒤로 버튼(44) + 가운데 제목 + 오른쪽 글자 (예: 1/6) */
export function TopBar({ onBack, title, right }: { onBack?: () => void; title?: string; right?: string }) {
  return (
    <header className="top-bar">
      {onBack ? (
        <button type="button" className="top-bar-back" aria-label="뒤로" onClick={onBack}>
          <Icon name="caret-left" size={24} />
        </button>
      ) : (
        <span className="top-bar-back" />
      )}
      <span className="top-bar-title">{title}</span>
      <span className="top-bar-right">{right}</span>
    </header>
  );
}

/** 앱 로고: 초록 사각형 안 흰 말풍선 + 새싹 (목업 G-01) */
export function Logo() {
  return (
    <span className="logo" aria-hidden="true">
      <svg width="40" height="40" viewBox="0 0 40.3 40.3" fill="none">
        <path
          transform="translate(3.8 3.8)"
          fill="#fff"
          d="M16.3516 0C7.32047 0 0 6.76074 0 15.3453C0 19.9741 2.13828 24.1311 5.53438 26.9612L4.15078 32.3258C4.11856 32.4607 4.12416 32.6019 4.16696 32.7339C4.20976 32.8659 4.28811 32.9835 4.39339 33.0738C4.49868 33.1642 4.62684 33.2237 4.76377 33.246C4.90071 33.2682 5.04113 33.2523 5.16961 33.2L11.3706 30.4957C12.9429 30.917 14.6095 31.1434 16.3516 31.1434C25.3827 31.1434 32.7031 24.3827 32.7031 15.7981C32.7031 7.21355 25.3827 0 16.3516 0Z"
        />
        <path d="M19.5 21.1V27.7" stroke="#18A04D" strokeWidth="3.15" strokeLinecap="round" />
        <path transform="translate(12.7 14.4)" fill="#18A04D" d="M6.79219 6.66641C2.89297 6.66641 0 4.08789 0 0C3.96211 0 6.79219 2.51562 6.79219 6.66641Z" />
        <path transform="translate(19.7 11.2)" fill="#18A04D" d="M0 7.54688C0 3.20742 2.95586 0 7.29531 0C7.29531 4.33945 4.33945 7.54688 0 7.54688Z" />
      </svg>
    </span>
  );
}
