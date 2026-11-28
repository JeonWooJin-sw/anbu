// 위아래로 굴려 고르는 휠 한 줄 (목업 G-05). 가운데 칸이 고른 값이다.
// 스크롤이 멈추면 가운데 칸 값으로 바꾸고, 칸을 누르면 그 칸으로 굴러간다. 키보드는 위아래 화살표.
import { useEffect, useId, useRef, type KeyboardEvent } from 'react';

/** 한 칸 높이(px). CSS .wheel-item과 같아야 한다 */
const ITEM = 44;
/** 스크롤이 이만큼 멈춰 있으면 고른 것으로 본다 */
const SETTLE_MS = 120;

interface WheelProps<T extends string | number> {
  label: string;
  items: readonly { value: T; text: string }[];
  value: T;
  onChange: (value: T) => void;
}

export function Wheel<T extends string | number>({ label, items, value, onChange }: WheelProps<T>) {
  const id = useId();
  const ref = useRef<HTMLDivElement>(null);
  const timer = useRef<number | undefined>(undefined);
  const index = Math.max(0, items.findIndex((it) => it.value === value));

  // 값이 바뀌면(처음 열 때 포함) 그 칸이 가운데 오게 맞춘다
  useEffect(() => {
    const el = ref.current;
    if (el && Math.round(el.scrollTop / ITEM) !== index) el.scrollTop = index * ITEM;
  }, [index]);

  useEffect(() => () => window.clearTimeout(timer.current), []);

  const onScroll = () => {
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => {
      const el = ref.current;
      if (!el) return;
      const i = Math.min(items.length - 1, Math.max(0, Math.round(el.scrollTop / ITEM)));
      const picked = items[i];
      if (picked && picked.value !== value) onChange(picked.value);
    }, SETTLE_MS);
  };

  const pick = (i: number) => ref.current?.scrollTo({ top: i * ITEM, behavior: 'smooth' });

  const onKeyDown = (e: KeyboardEvent) => {
    const step = e.key === 'ArrowDown' ? 1 : e.key === 'ArrowUp' ? -1 : 0;
    const next = items[index + step];
    if (!step || !next) return;
    e.preventDefault();
    onChange(next.value);
  };

  return (
    <div
      ref={ref}
      className="wheel"
      role="listbox"
      aria-label={label}
      aria-activedescendant={`${id}-${index}`}
      tabIndex={0}
      onScroll={onScroll}
      onKeyDown={onKeyDown}
    >
      {items.map((it, i) => (
        <div
          key={it.value}
          id={`${id}-${i}`}
          role="option"
          aria-selected={i === index}
          className="wheel-item"
          data-distance={Math.min(2, Math.abs(i - index))}
          onClick={() => pick(i)}
        >
          {it.text}
        </div>
      ))}
    </div>
  );
}
