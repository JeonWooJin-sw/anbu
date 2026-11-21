import { ICON_PATHS } from './icon-paths';

export type IconName = keyof typeof ICON_PATHS;

export interface IconProps {
  name: IconName;
  /** 한 변 크기(px). 목업 값 그대로 준다 */
  size: number;
  className?: string;
}

/** 목업 아이콘. 색은 글자색(currentColor)을 따른다. 장식용이라 화면 낭독기는 읽지 않는다 */
export function Icon({ name, size, className }: IconProps) {
  return (
    <svg
      className={className}
      width={size}
      height={size}
      viewBox="0 0 256 256"
      fill="currentColor"
      aria-hidden="true"
      focusable="false"
    >
      <path d={ICON_PATHS[name]} />
    </svg>
  );
}
